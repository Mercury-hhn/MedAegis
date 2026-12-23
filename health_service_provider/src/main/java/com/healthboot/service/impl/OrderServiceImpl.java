package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.booking.BookingDelayQueueHelper;
import com.healthboot.booking.BookingInventoryGuard;
import com.healthboot.constant.MessageConstant;
import com.healthboot.constant.RedisMessageConstant;
import com.healthboot.dao.MemberDao;
import com.healthboot.dao.MemberMessageDao;
import com.healthboot.dao.OrderDao;
import com.healthboot.dao.OrderSettingDao;
import com.healthboot.dao.ReportDao;
import com.healthboot.dto.StockReconcileReportDto;
import com.healthboot.entity.Conditions;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.observability.HealthMetricsRecorder;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.MemberMessage;
import com.healthboot.pojo.Order;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.security.PiiCryptoHelper;
import com.healthboot.service.OrderService;
import com.healthboot.utils.DateUtils;
import org.apache.dubbo.config.annotation.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    @Autowired
    private OrderDao orderDao;
    @Autowired
    private OrderSettingDao orderSettingDao;
    @Autowired
    private MemberDao memberDao;
    @Autowired
    private ReportDao reportDao;
    @Autowired
    private JedisPool jedisPool;
    @Autowired(required = false)
    private MemberMessageDao memberMessageDao;
    @Autowired(required = false)
    private NotificationSender notificationSender;
    @Autowired(required = false)
    private OutboxEventRelayService outboxEventRelayService;
    @Autowired(required = false)
    private BookingStockReconcilerService bookingStockReconcilerService;

    public void setOrderDao(OrderDao orderDao) {
        this.orderDao = orderDao;
    }

    public void setOrderSettingDao(OrderSettingDao orderSettingDao) {
        this.orderSettingDao = orderSettingDao;
    }

    public void setMemberDao(MemberDao memberDao) {
        this.memberDao = memberDao;
    }

    public void setReportDao(ReportDao reportDao) {
        this.reportDao = reportDao;
    }

    public void setJedisPool(JedisPool jedisPool) {
        this.jedisPool = jedisPool;
    }

    public void setOutboxEventRelayService(OutboxEventRelayService outboxEventRelayService) {
        this.outboxEventRelayService = outboxEventRelayService;
    }

    public void setBookingStockReconcilerService(BookingStockReconcilerService bookingStockReconcilerService) {
        this.bookingStockReconcilerService = bookingStockReconcilerService;
    }

    private BookingInventoryGuard inventoryGuard() {
        return new BookingInventoryGuard(jedisPool);
    }

    @Override
    public String issueIdempotencyToken(Integer memberId) {
        String subject = memberId == null ? "ANY" : ("MEMBER:" + memberId);
        return inventoryGuard().issueIdempotencyToken(subject, BookingInventoryGuard.DEFAULT_TOKEN_TTL_SECONDS);
    }

    // 体检预约（后台/通用接口）
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result order(Map map) throws Exception {
        String orderDate = map == null ? null : (String) map.get("orderDate");
        if (orderDate == null || orderDate.trim().isEmpty()) {
            return new Result(false, MessageConstant.SELECTED_DATE_CANNOT_ORDER);
        }
        orderDate = orderDate.trim();
        Date date = DateUtils.parseString2Date(orderDate);
        OrderSetting orderSetting = orderSettingDao.findByOrderDate(date);
        if (orderSetting == null || orderSetting.getNumber() <= 0) {
            return new Result(false, MessageConstant.SELECTED_DATE_CANNOT_ORDER);
        }

        String telephone = map == null ? null : (String) map.get("telephone");
        telephone = telephone == null ? "" : telephone.trim();
        if (telephone.isEmpty()) {
            return new Result(false, "手机号不能为空");
        }

        String setmealIdText = map == null ? null : String.valueOf(map.get("setmealId"));
        Integer setmealId;
        try {
            setmealId = Integer.parseInt(setmealIdText);
        } catch (Exception ignored) {
            return new Result(false, "setmealId格式不正确");
        }

        String appointmentSlot = resolveAppointmentSlot(map.get("appointmentSlot"), orderDate, null);
        if (appointmentSlot == null || appointmentSlot.trim().isEmpty()) {
            return new Result(false, "请选择有效的预约时段");
        }

        BookingInventoryGuard guard = inventoryGuard();
        String idempotencyToken = extractToken(map);
        if (idempotencyToken != null && !guard.consumeIdempotencyToken(idempotencyToken, extractTokenSubject(map))) {
            return new Result(false, "请勿重复提交（幂等令牌无效或已使用）");
        }

        String lockKey = buildOrderLockKey(telephone, orderDate, setmealId);
        String lockToken = null;
        boolean redisPreDeducted = false;
        boolean committed = false;
        final Date finalDate = date;
        try {
            if (jedisPool != null) {
                lockToken = tryAcquireLockShort(lockKey, 15);
                if (lockToken == null) {
                    return new Result(false, "请勿重复提交");
                }
            }

            Member member = findOrCreateMember(telephone, map);
            if (hasActiveDuplicateOrder(member.getId(), date, setmealId)) {
                return new Result(false, MessageConstant.HAS_ORDERED);
            }

            // 第一道防线：Redis + Lua 原子预扣库存
            BookingInventoryGuard.PreDeductResult pre = guard.preDeductStock(orderDate, () -> queryDbRemaining(finalDate));
            if (pre == BookingInventoryGuard.PreDeductResult.SOLD_OUT) {
                return new Result(false, MessageConstant.ORDER_FULL);
            }
            redisPreDeducted = (pre == BookingInventoryGuard.PreDeductResult.DEDUCTED);

            // 第二道防线：MySQL 条件更新乐观锁兜底
            int reserved = orderSettingDao.incReservationsByOrderDate(date);
            if (reserved <= 0) {
                guard.syncStock(orderDate, 0);
                redisPreDeducted = false;
                return new Result(false, MessageConstant.ORDER_FULL);
            }

            Order order = new Order();
            order.setMemberId(member.getId());
            order.setOrderDate(date);
            order.setOrderType((String) map.get("orderType"));
            order.setOrderStatus(Order.ORDERSTATUS_NO);
            order.setSetmealId(setmealId);
            order.setAppointmentSlot(appointmentSlot);
            order.setAppointmentCode(buildAppointmentCode(date));
            orderDao.add(order);
            recordOutboxSafe("ORDER_CREATED:" + order.getId(), String.valueOf(order.getId()), "ORDER_CREATED",
                    varsOf("orderId", order.getId(), "memberId", member.getId(), "orderDate", orderDate, "setmealId", setmealId));
            committed = true;
            return new Result(true, MessageConstant.ORDER_SUCCESS, order.getId());
        } catch (Exception ex) {
            markRollbackOnlySafe();
            throw ex;
        } finally {
            if (redisPreDeducted && !committed) {
                guard.releaseStock(orderDate, orderSetting.getNumber());
            }
            releaseLockShort(lockKey, lockToken);
        }
    }

    // 根据id查询预约信息
    @Override
    public Map findById(Integer id) throws Exception {
        Map map = orderDao.findById4Detail(id);
        if (map != null) {
            Date date = (Date) map.get("orderDate");
            String orderDate = DateUtils.parseDate2String(date);
            map.put("orderDate", orderDate);
        }
        return map;
    }

    /**
     * 移动端高并发预约提交（幂等令牌原子消费 + Redis+Lua 原子预扣 + MySQL 乐观条件更新兜底 + 异常自动回补）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result submit(Map dataMap) {
        String lockKey = null;
        String lockToken = null;
        String orderDate = null;
        int maxNumber = 0;
        boolean redisPreDeducted = false;
        boolean committed = false;
        BookingInventoryGuard guard = inventoryGuard();

        try {
            // 1. 全部参数前置校验（先校验后扣库存，根治异常分支号源泄漏）
            String telephone = dataMap == null ? null : (String) dataMap.get("telephone");
            telephone = telephone == null ? "" : telephone.trim();
            String inputValidateCode = dataMap == null ? null : (String) dataMap.get("validateCode");
            if (telephone.isEmpty() || inputValidateCode == null || inputValidateCode.trim().isEmpty()) {
                return new Result(false, MessageConstant.TELEPHONE_VALIDATECODE_NOTNULL);
            }

            orderDate = dataMap.get("orderDate") == null ? "" : String.valueOf(dataMap.get("orderDate")).trim();
            if (orderDate.isEmpty()) {
                return new Result(false, MessageConstant.SELECTED_DATE_CANNOT_ORDER);
            }
            Date order_Date = DateUtils.parseString2Date(orderDate);

            Object setmealIdObj = dataMap.get("setmealId");
            Integer setmealId;
            try {
                setmealId = Integer.parseInt(String.valueOf(setmealIdObj));
            } catch (Exception ignored) {
                return new Result(false, "setmealId不能为空");
            }

            Integer addressId = toInteger(dataMap.get("addressId"));
            if (addressId == null) {
                return new Result(false, "请选择体检机构");
            }

            if (jedisPool == null) {
                return new Result(false, "验证码服务不可用");
            }

            // 2. 一次性幂等令牌 Lua 原子消费（短借短还，杜绝连接池嵌套持锁）
            String idempotencyToken = extractToken(dataMap);
            if (idempotencyToken != null && !guard.consumeIdempotencyToken(idempotencyToken, extractTokenSubject(dataMap))) {
                HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "idempotency_reject");
                return new Result(false, "请勿重复提交（幂等令牌无效或已使用）");
            }

            // 3. 验证码校验（短借短还）
            String validateCodeKey = telephone + RedisMessageConstant.SENDTYPE_ORDER;
            String generateValidateCode = redisGetShort(validateCodeKey);
            if (generateValidateCode == null || !generateValidateCode.equals(inputValidateCode.trim())) {
                return new Result(false, MessageConstant.VALIDATECODE_ERROR);
            }

            OrderSetting orderSetting = orderSettingDao.findByOrderDate(order_Date);
            if (orderSetting == null || orderSetting.getNumber() <= 0) {
                return new Result(false, MessageConstant.SELECTED_DATE_CANNOT_ORDER);
            }
            maxNumber = orderSetting.getNumber();

            String appointmentSlot = resolveAppointmentSlot(dataMap.get("appointmentSlot"), orderDate, addressId);
            if (appointmentSlot == null || appointmentSlot.trim().isEmpty()) {
                return new Result(false, "请选择有效的预约时段");
            }

            // 4. 会员级分布式防重锁（短借短还）
            lockKey = buildOrderLockKey(telephone, orderDate, setmealId);
            lockToken = tryAcquireLockShort(lockKey, 15);
            if (lockToken == null) {
                HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "duplicate_reject");
                return new Result(false, "请勿重复提交");
            }

            // 5. 查询/创建会员并检查同日同套餐有效重复预约
            Member member = findOrCreateMember(telephone, dataMap);
            Integer memberId = member.getId();
            if (hasActiveDuplicateOrder(memberId, order_Date, setmealId)) {
                HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "duplicate_reject");
                return new Result(false, MessageConstant.HAS_ORDERED);
            }

            // 6. 第一道防线：Redis + Lua 原子预扣号源（挡住超额并发打穿 MySQL）
            final Date targetDate = order_Date;
            BookingInventoryGuard.PreDeductResult pre = guard.preDeductStock(orderDate, () -> queryDbRemaining(targetDate));
            if (pre == BookingInventoryGuard.PreDeductResult.SOLD_OUT) {
                HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "sold_out");
                return new Result(false, MessageConstant.ORDER_FULL);
            }
            redisPreDeducted = (pre == BookingInventoryGuard.PreDeductResult.DEDUCTED);

            // 7. 第二道防线：MySQL 条件更新乐观锁兜底（reservations < number）
            int reserved = orderSettingDao.incReservationsByOrderDate(order_Date);
            if (reserved <= 0) {
                guard.syncStock(orderDate, 0);
                redisPreDeducted = false;
                HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "sold_out");
                return new Result(false, MessageConstant.ORDER_FULL);
            }

            // 8. 落库预约订单
            Order order1 = new Order(memberId, order_Date, Order.ORDERTYPE_WEIXIN, Order.ORDERSTATUS_NO, setmealId, addressId);
            order1.setPatientName(dataMap.get("patientName") == null ? (String) dataMap.get("name") : String.valueOf(dataMap.get("patientName")));
            order1.setPatientIdCard(dataMap.get("patientIdCard") == null ? (String) dataMap.get("idCard") : String.valueOf(dataMap.get("patientIdCard")));
            order1.setAppointmentSlot(appointmentSlot);
            order1.setAppointmentCode(buildAppointmentCode(order_Date));
            orderDao.add(order1);
            recordOutboxSafe("ORDER_CREATED:" + order1.getId(), String.valueOf(order1.getId()), "ORDER_CREATED",
                    varsOf("orderId", order1.getId(), "memberId", memberId, "orderDate", orderDate,
                            "setmealId", setmealId, "appointmentSlot", appointmentSlot));
            committed = true;

            redisDelShort(validateCodeKey);

            addOrderMessage(memberId, order1.getId(), orderDate);
            sendMemberEmailAsync(null,
                    memberId,
                    "ORDER_SUCCESS",
                    varsOf("memberName", dataMap.get("name"), "orderDate", orderDate),
                    "体检预约与报告管理系统-预约成功提醒",
                    "尊敬的用户，恭喜您预约成功。请在" + orderDate + "前到指定医院就诊。");
            sendMemberSmsAsync(telephone,
                    memberId,
                    "ORDER_SUCCESS",
                    varsOf("memberName", dataMap.get("name"), "orderDate", orderDate),
                    "尊敬的用户，恭喜您预约成功。请在" + orderDate + "前到指定医院就诊。");

            HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "success");
            return new Result(true, MessageConstant.ORDER_SUCCESS, order1.getId());
        } catch (Exception e) {
            markRollbackOnlySafe();
            HealthMetricsRecorder.recordBookingSubmitSafe("mobile", "error");
            log.error("submit order failed: {}", summarizeOrderPayload(dataMap), e);
            return new Result(false, "预约失败，请稍后重试");
        } finally {
            if (redisPreDeducted && !committed && orderDate != null && !orderDate.isEmpty()) {
                guard.releaseStock(orderDate, maxNumber);
            }
            releaseLockShort(lockKey, lockToken);
        }
    }

    @Override
    public List<Map<String, Object>> listSlotOptions(String orderDate, Integer addressId) {
        if (orderDate == null || orderDate.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            Date date = DateUtils.parseString2Date(orderDate.trim());
            OrderSetting orderSetting = orderSettingDao.findByOrderDate(date);
            if (orderSetting == null || orderSetting.getNumber() <= 0) {
                return Collections.emptyList();
            }
            List<Map<String, Object>> rows = orderDao.countSlotReservations(date);
            Map<String, Integer> bookedBySlot = new HashMap<>();
            int knownBooked = 0;
            if (rows != null) {
                for (Map<String, Object> row : rows) {
                    if (row == null) {
                        continue;
                    }
                    String slot = row.get("appointmentSlot") == null ? "" : String.valueOf(row.get("appointmentSlot")).trim();
                    Integer booked = toInteger(row.get("bookedCount"));
                    if (slot.isEmpty() || booked == null || booked < 0) {
                        continue;
                    }
                    bookedBySlot.put(slot, booked);
                    knownBooked += booked;
                }
            }

            int slotSize = DEFAULT_APPOINTMENT_SLOTS.length;
            int totalReservations = Math.max(0, orderSetting.getReservations());
            int unassigned = Math.max(0, totalReservations - knownBooked);
            int totalRemain = Math.max(0, orderSetting.getNumber() - totalReservations);
            int baseCapacity = orderSetting.getNumber() / slotSize;
            int extra = orderSetting.getNumber() % slotSize;

            List<Map<String, Object>> result = new ArrayList<>();
            for (int i = 0; i < slotSize; i++) {
                String label = DEFAULT_APPOINTMENT_SLOTS[i];
                int capacity = baseCapacity + (i < extra ? 1 : 0);
                int booked = bookedBySlot.containsKey(label) ? bookedBySlot.get(label) : 0;
                if (unassigned > 0) {
                    int consume = Math.min(unassigned, Math.max(0, capacity - booked));
                    booked += consume;
                    unassigned -= consume;
                }
                int remain = Math.max(0, capacity - booked);
                if (remain > totalRemain) {
                    remain = totalRemain;
                }
                totalRemain = Math.max(0, totalRemain - remain);

                Map<String, Object> option = new LinkedHashMap<>();
                option.put("code", label);
                option.put("label", label);
                option.put("period", i < 2 ? "AM" : "PM");
                option.put("capacity", capacity);
                option.put("bookedCount", booked);
                option.put("remain", remain);
                option.put("enabled", remain > 0);
                result.add(option);
            }
            return result;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private void addOrderMessage(Integer memberId, Integer orderId, String orderDate) {
        if (memberId == null || orderId == null || memberMessageDao == null) {
            return;
        }
        try {
            String dateText = orderDate == null ? "-" : orderDate;
            if (notificationSender != null) {
                notificationSender.sendInAppTemplate(memberId,
                        "ORDER_SUCCESS",
                        varsOf("orderDate", dateText),
                        "ORDER",
                        "预约成功提醒",
                        "您已成功预约，体检日期：" + dateText + "。请按时到诊。",
                        "ORDER_DETAIL",
                        orderId,
                        null);
                return;
            }
            MemberMessage message = new MemberMessage();
            message.setMemberId(memberId);
            message.setCategory("ORDER");
            message.setTitle("预约成功提醒");
            message.setContent("您已成功预约，体检日期：" + dateText + "。请按时到诊。");
            message.setLinkType("ORDER_DETAIL");
            message.setLinkId(orderId);
            message.setIsRead(0);
            memberMessageDao.insert(message);
        } catch (Exception ignored) {
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result cancel(Integer memberId, Integer orderId, String reason) {
        if (memberId == null || orderId == null) {
            return new Result(false, "参数不能为空");
        }
        String opLockKey = "ORDER:OP:LOCK:" + orderId;
        String opLockToken = null;
        if (jedisPool != null) {
            opLockToken = tryAcquireLockShort(opLockKey, 10);
            if (opLockToken == null) {
                return new Result(false, "操作处理中，请勿重复点击");
            }
        }
        try {
            Order order = orderDao.findByIdForMember(orderId, memberId);
            if (order == null) {
                return new Result(false, "订单不存在或无权访问");
            }
            if ("已取消".equals(order.getOrderStatus())) {
                return new Result(false, "该预约已取消");
            }
            if (!Order.ORDERSTATUS_NO.equals(order.getOrderStatus())) {
                return new Result(false, "仅支持取消未到诊预约");
            }
            if (isBeforeToday(order.getOrderDate())) {
                return new Result(false, "该预约已过期，无法取消");
            }
            Integer reportCount = reportDao == null ? 0 : reportDao.countHealthReportsByOrderId(orderId);
            if (reportCount != null && reportCount > 0) {
                return new Result(false, "该预约已生成报告，无法取消");
            }

            String cancelReason = reason == null ? "" : reason.trim();
            if (cancelReason.length() > 200) {
                cancelReason = cancelReason.substring(0, 200);
            }
            // SQL 条件更新状态机兜底：仅当 orderStatus='未到诊' 时返回 1，并发重复取消必返回 0
            int updated = orderDao.cancelById(orderId, new Date(), cancelReason);
            if (updated <= 0) {
                return new Result(false, "该预约已取消或状态已变更，请勿重复操作");
            }

            try {
                if (order.getOrderDate() != null) {
                    orderSettingDao.decReservationsByOrderDate(order.getOrderDate());
                    syncOrReleaseRedisAfterDecrement(order.getOrderDate());
                }
            } catch (Exception ignored) {
            }

            if (jedisPool != null) {
                new BookingDelayQueueHelper(jedisPool).remove(orderId, memberId);
            }
            String orderDateText = safeDateText(order.getOrderDate());
            recordOutboxSafe("ORDER_CANCELLED:" + orderId, String.valueOf(orderId), "ORDER_CANCELLED",
                    varsOf("orderId", orderId, "memberId", memberId, "orderDate", orderDateText, "reason", cancelReason));

            addCancelMessage(memberId, orderId, order.getOrderDate(), cancelReason);
            sendMemberEmailAsync(null,
                    memberId,
                    "ORDER_CANCEL",
                    varsOf("orderDate", orderDateText,
                            "reason", cancelReason),
                    "体检预约与报告管理系统-预约取消提醒",
                    "您的预约已取消，体检日期：" + orderDateText + "。");
            sendMemberSmsAsync(null,
                    memberId,
                    "ORDER_CANCEL",
                    varsOf("orderDate", orderDateText,
                            "reason", cancelReason),
                    "您的预约已取消，体检日期：" + orderDateText + "。");
            return new Result(true, "取消成功");
        } finally {
            releaseLockShort(opLockKey, opLockToken);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result reschedule(Integer memberId, Integer orderId, String newOrderDate, String appointmentSlot, String reason) {
        if (memberId == null || orderId == null) {
            return new Result(false, "参数不能为空");
        }
        if (newOrderDate == null || newOrderDate.trim().isEmpty()) {
            return new Result(false, "newOrderDate不能为空");
        }
        String opLockKey = "ORDER:OP:LOCK:" + orderId;
        String opLockToken = null;
        if (jedisPool != null) {
            opLockToken = tryAcquireLockShort(opLockKey, 15);
            if (opLockToken == null) {
                return new Result(false, "改期处理中，请勿重复点击");
            }
        }
        BookingInventoryGuard guard = inventoryGuard();
        boolean redisPreDeducted = false;
        boolean committed = false;
        String trimmedNewDate = newOrderDate.trim();
        int targetMaxNumber = 0;
        try {
            Order order = orderDao.findByIdForMember(orderId, memberId);
            if (order == null) {
                return new Result(false, "订单不存在或无权访问");
            }
            if ("已取消".equals(order.getOrderStatus())) {
                return new Result(false, "该预约已取消");
            }
            if (!Order.ORDERSTATUS_NO.equals(order.getOrderStatus())) {
                return new Result(false, "仅支持改期未到诊预约");
            }
            if (isBeforeToday(order.getOrderDate())) {
                return new Result(false, "该预约已过期，无法改期");
            }
            Integer reportCount = reportDao == null ? 0 : reportDao.countHealthReportsByOrderId(orderId);
            if (reportCount != null && reportCount > 0) {
                return new Result(false, "该预约已生成报告，无法改期");
            }
            Integer rescheduleCount = order.getRescheduleCount() == null ? 0 : order.getRescheduleCount();
            if (rescheduleCount >= 1) {
                return new Result(false, "该预约已改期过，无法再次改期");
            }

            Date targetDate;
            try {
                targetDate = DateUtils.parseString2Date(trimmedNewDate);
            } catch (Exception e) {
                return new Result(false, "日期格式不正确，请使用 yyyy-MM-dd");
            }
            if (isBeforeToday(targetDate)) {
                return new Result(false, "改期日期不能早于今天");
            }
            if (order.getOrderDate() != null && order.getOrderDate().equals(targetDate)) {
                return new Result(false, "改期日期与原预约日期相同");
            }

            OrderSetting targetSetting = orderSettingDao.findByOrderDate(targetDate);
            if (targetSetting == null || targetSetting.getNumber() <= 0) {
                return new Result(false, "所选日期不可预约");
            }
            targetMaxNumber = targetSetting.getNumber();
            String targetSlot = resolveAppointmentSlot(appointmentSlot, trimmedNewDate, order.getAddress_id());
            if (targetSlot == null || targetSlot.trim().isEmpty()) {
                return new Result(false, "请选择有效的改期时段");
            }

            Date oldDate = order.getOrderDate();
            String rescheduleReason = reason == null ? "" : reason.trim();
            if (rescheduleReason.length() > 200) {
                rescheduleReason = rescheduleReason.substring(0, 200);
            }

            // 新日期 Redis+Lua 原子预扣
            BookingInventoryGuard.PreDeductResult pre = guard.preDeductStock(trimmedNewDate, () -> queryDbRemaining(targetDate));
            if (pre == BookingInventoryGuard.PreDeductResult.SOLD_OUT) {
                return new Result(false, "所选日期已约满");
            }
            redisPreDeducted = (pre == BookingInventoryGuard.PreDeductResult.DEDUCTED);

            // 新日期 MySQL 条件更新乐观锁兜底
            int reserved = orderSettingDao.incReservationsByOrderDate(targetDate);
            if (reserved <= 0) {
                guard.syncStock(trimmedNewDate, 0);
                redisPreDeducted = false;
                return new Result(false, "所选日期已约满");
            }

            // SQL 状态机原子改期：同时要求 orderStatus='未到诊' AND IFNULL(rescheduleCount,0)=0
            int updated = orderDao.rescheduleById(orderId, memberId, targetDate, rescheduleReason);
            if (updated <= 0) {
                markRollbackOnlySafe();
                return new Result(false, "该预约已改期或状态已变更，请勿重复操作");
            }
            String newAppointmentCode = buildAppointmentCode(targetDate);
            int metaUpdated = orderDao.updateAppointmentMeta(orderId, targetSlot, newAppointmentCode);
            if (metaUpdated <= 0) {
                markRollbackOnlySafe();
                return new Result(false, "改期失败，请稍后重试");
            }
            committed = true;

            try {
                if (oldDate != null) {
                    orderSettingDao.decReservationsByOrderDate(oldDate);
                    syncOrReleaseRedisAfterDecrement(oldDate);
                }
            } catch (Exception ignored) {
            }

            String oldDateText = safeDateText(oldDate);
            String newDateText = safeDateText(targetDate);
            recordOutboxSafe("ORDER_RESCHEDULED:" + orderId + ":" + newDateText, String.valueOf(orderId), "ORDER_RESCHEDULED",
                    varsOf("orderId", orderId, "memberId", memberId, "oldDate", oldDateText,
                            "newDate", newDateText, "newSlot", targetSlot, "reason", rescheduleReason));

            addRescheduleMessage(memberId, orderId, oldDate, targetDate, targetSlot, rescheduleReason);
            sendMemberEmailAsync(null,
                    memberId,
                    "ORDER_RESCHEDULE",
                    varsOf("oldDate", oldDateText,
                            "newDate", newDateText,
                            "newSlot", targetSlot,
                            "reason", rescheduleReason),
                    "体检预约与报告管理系统-预约改期提醒",
                    "您的预约已改期，原日期：" + oldDateText + "，新日期：" + newDateText + "，新时段：" + targetSlot + "。");
            sendMemberSmsAsync(null,
                    memberId,
                    "ORDER_RESCHEDULE",
                    varsOf("oldDate", oldDateText,
                            "newDate", newDateText,
                            "newSlot", targetSlot,
                            "reason", rescheduleReason),
                    "您的预约已改期，原日期：" + oldDateText + "，新日期：" + newDateText + "，新时段：" + targetSlot + "。");
            return new Result(true, "改期成功", varsOf("orderDate", newDateText, "appointmentSlot", targetSlot, "appointmentCode", newAppointmentCode));
        } finally {
            if (redisPreDeducted && !committed) {
                guard.releaseStock(trimmedNewDate, targetMaxNumber);
            }
            releaseLockShort(opLockKey, opLockToken);
        }
    }

    @Override
    public StockReconcileReportDto reconcileBookingStock(int horizonDays) {
        if (bookingStockReconcilerService == null) {
            return new StockReconcileReportDto();
        }
        return bookingStockReconcilerService.reconcileRange(horizonDays, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result cancelExpiredOrder(Integer orderId, Integer memberId) {
        if (orderId == null || memberId == null) {
            return new Result(false, "参数不能为空");
        }
        String opLockKey = "ORDER:OP:LOCK:" + orderId;
        String opLockToken = null;
        if (jedisPool != null) {
            opLockToken = tryAcquireLockShort(opLockKey, 10);
            if (opLockToken == null) {
                return new Result(false, "订单正在处理");
            }
        }
        try {
            Order order = orderDao.findByIdForMember(orderId, memberId);
            if (order == null || !Order.ORDERSTATUS_NO.equals(order.getOrderStatus())) {
                return new Result(false, "无需释放");
            }
            int updated = orderDao.cancelById(orderId, new Date(), "超时未确认自动释放号源");
            if (updated <= 0) {
                return new Result(false, "无需释放");
            }
            if (order.getOrderDate() != null) {
                orderSettingDao.decReservationsByOrderDate(order.getOrderDate());
                syncOrReleaseRedisAfterDecrement(order.getOrderDate());
            }
            String orderDateText = safeDateText(order.getOrderDate());
            recordOutboxSafe("ORDER_TIMEOUT_RELEASED:" + orderId, String.valueOf(orderId), "ORDER_TIMEOUT_RELEASED",
                    varsOf("orderId", orderId, "memberId", memberId, "orderDate", orderDateText));
            return new Result(true, "超时订单已释放");
        } finally {
            releaseLockShort(opLockKey, opLockToken);
        }
    }

    private void recordOutboxSafe(String eventKey, String aggregateId, String eventType, Map<String, Object> payload) {
        if (outboxEventRelayService != null) {
            outboxEventRelayService.recordEvent(eventKey, "ORDER", aggregateId, eventType, payload);
        }
    }

    @Override
    public Map findDetailForMember(Integer memberId, Integer orderId) {
        if (memberId == null || orderId == null) {
            return null;
        }
        return orderDao.findDetailForMember(memberId, orderId);
    }

    @Override
    public List<Map<String, Object>> cancelReasonStats(String startDate, String endDate, Integer limit, List<Integer> institutionIds) {
        if (orderDao == null) {
            return Collections.emptyList();
        }
        int size = limit == null || limit < 1 ? 10 : Math.min(limit, 50);
        String s = startDate == null ? "" : startDate.trim();
        String e = endDate == null ? "" : endDate.trim();
        try {
            List<Map<String, Object>> data = orderDao.countCancelReasonStats(s, e, size, institutionIds);
            return data == null ? Collections.emptyList() : data;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private String redisGetShort(String key) {
        if (jedisPool == null || key == null) {
            return null;
        }
        try (Jedis j = jedisPool.getResource()) {
            return j.get(key);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void redisDelShort(String key) {
        if (jedisPool == null || key == null) {
            return;
        }
        try (Jedis j = jedisPool.getResource()) {
            j.del(key);
        } catch (Exception ignored) {
        }
    }

    private String tryAcquireLockShort(String lockKey, int ttlSeconds) {
        if (jedisPool == null || lockKey == null || lockKey.trim().isEmpty()) {
            return null;
        }
        try (Jedis j = jedisPool.getResource()) {
            return tryAcquireLock(j, lockKey, ttlSeconds);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void releaseLockShort(String lockKey, String lockToken) {
        if (jedisPool == null || lockKey == null || lockToken == null) {
            return;
        }
        try (Jedis j = jedisPool.getResource()) {
            releaseLock(j, lockKey, lockToken);
        } catch (Exception ignored) {
        }
    }

    private Member findOrCreateMember(String telephone, Map dataMap) {
        Member member = null;
        String phoneHash = PiiCryptoHelper.blindIndexIfConfigured(telephone);
        if (phoneHash != null) {
            member = memberDao.findByPhoneHash(phoneHash);
        }
        if (member == null) {
            member = memberDao.findByTelephone(telephone);
        }
        if (member == null) {
            member = memberDao.findByEmail(telephone);
        }
        if (member != null) {
            return member;
        }
        member = new Member();
        member.setName((String) dataMap.get("name"));
        member.setPhoneNumber(telephone);
        if (telephone.contains("@")) {
            member.setEmail(telephone);
        }
        member.setIdCard((String) dataMap.get("idCard"));
        member.setSex((String) dataMap.get("sex"));
        member.setRegTime(new Date());
        memberDao.add(member);
        return member;
    }

    private boolean hasActiveDuplicateOrder(Integer memberId, Date orderDate, Integer setmealId) {
        if (memberId == null || orderDate == null || setmealId == null) {
            return false;
        }
        return orderDao.countActiveOrders(memberId, orderDate, setmealId) > 0;
    }

    private int queryDbRemaining(Date date) {
        OrderSetting latest = orderSettingDao.findByOrderDate(date);
        if (latest == null) {
            return 0;
        }
        return Math.max(0, latest.getNumber() - latest.getReservations());
    }

    private void syncOrReleaseRedisAfterDecrement(Date date) {
        try {
            String dateText = DateUtils.parseDate2String(date);
            OrderSetting latest = orderSettingDao.findByOrderDate(date);
            if (latest != null) {
                inventoryGuard().syncStock(dateText, Math.max(0, latest.getNumber() - latest.getReservations()));
            }
        } catch (Exception ignored) {
        }
    }

    private String extractToken(Map map) {
        if (map == null || map.get("idempotencyToken") == null) {
            return null;
        }
        String t = String.valueOf(map.get("idempotencyToken")).trim();
        return t.isEmpty() ? null : t;
    }

    private String extractTokenSubject(Map map) {
        if (map == null || map.get("_loginMemberId") == null) {
            return "";
        }
        return "MEMBER:" + String.valueOf(map.get("_loginMemberId")).trim();
    }

    private void markRollbackOnlySafe() {
        try {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        } catch (Exception ignored) {
        }
    }

    private void releaseLockQuietly(Jedis jedis, String lockKey, String lockToken) {
        if (jedis != null) {
            try {
                if (lockToken != null && lockKey != null) {
                    releaseLock(jedis, lockKey, lockToken);
                }
            } catch (Exception ignored) {
            }
            try {
                jedis.close();
            } catch (Exception ignored) {
            }
        }
    }

    private boolean isBeforeToday(Date date) {
        if (date == null) {
            return true;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date today = cal.getTime();
        return date.before(today);
    }

    private static final String[] DEFAULT_APPOINTMENT_SLOTS = new String[]{
            "上午 08:00-09:30",
            "上午 09:30-11:00",
            "下午 13:30-15:00",
            "下午 15:00-16:30"
    };

    private String resolveAppointmentSlot(Object rawSlot, String orderDate, Integer addressId) {
        String selected = rawSlot == null ? "" : String.valueOf(rawSlot).trim();
        if (!selected.isEmpty()) {
            for (String standard : DEFAULT_APPOINTMENT_SLOTS) {
                if (standard.equals(selected)) {
                    return standard;
                }
            }
            return null;
        }
        List<Map<String, Object>> options = listSlotOptions(orderDate, addressId);
        if (options == null || options.isEmpty()) {
            return DEFAULT_APPOINTMENT_SLOTS[0];
        }
        for (Map<String, Object> option : options) {
            if (option == null) {
                continue;
            }
            boolean enabled = Boolean.TRUE.equals(option.get("enabled"));
            String label = option.get("label") == null ? "" : String.valueOf(option.get("label")).trim();
            if (enabled && !label.isEmpty()) {
                return label;
            }
        }
        return DEFAULT_APPOINTMENT_SLOTS[0];
    }

    private String buildAppointmentCode(Date orderDate) {
        String datePart;
        try {
            datePart = DateUtils.parseDate2String(orderDate == null ? new Date() : orderDate, "yyyyMMdd");
        } catch (Exception ignored) {
            datePart = new java.text.SimpleDateFormat("yyyyMMdd").format(new Date());
        }
        return "TJ" + datePart + UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
    }

    private String safeDateText(Date date) {
        if (date == null) {
            return "-";
        }
        try {
            String s = DateUtils.parseDate2String(date);
            return s == null || s.trim().isEmpty() ? "-" : s.trim();
        } catch (Exception ignored) {
            return "-";
        }
    }

    private void addCancelMessage(Integer memberId, Integer orderId, Date orderDate, String reason) {
        if (memberId == null || orderId == null || memberMessageDao == null) {
            return;
        }
        try {
            String dateText = orderDate == null ? "-" : DateUtils.parseDate2String(orderDate);
            String r = reason == null ? "" : reason.trim();
            if (r.length() > 120) {
                r = r.substring(0, 120);
            }

            if (notificationSender != null) {
                notificationSender.sendInAppTemplate(memberId,
                        "ORDER_CANCEL",
                        varsOf("orderDate", dateText, "reason", r),
                        "ORDER",
                        "预约已取消",
                        "您的预约已取消，体检日期：" + dateText + (r.isEmpty() ? "。" : "。原因：" + r),
                        "ORDER_DETAIL",
                        orderId,
                        null);
                return;
            }
            MemberMessage message = new MemberMessage();
            message.setMemberId(memberId);
            message.setCategory("ORDER");
            message.setTitle("预约已取消");
            message.setContent("您的预约已取消，体检日期：" + dateText + (r.isEmpty() ? "。" : "。原因：" + r));
            message.setLinkType("ORDER_DETAIL");
            message.setLinkId(orderId);
            message.setIsRead(0);
            memberMessageDao.insert(message);
        } catch (Exception ignored) {
        }
    }

    private void addRescheduleMessage(Integer memberId, Integer orderId, Date oldDate, Date newDate, String newSlot, String reason) {
        if (memberId == null || orderId == null || memberMessageDao == null) {
            return;
        }
        try {
            String oldText = oldDate == null ? "-" : DateUtils.parseDate2String(oldDate);
            String newText = newDate == null ? "-" : DateUtils.parseDate2String(newDate);
            String slotText = newSlot == null ? "" : newSlot.trim();
            String r = reason == null ? "" : reason.trim();
            if (r.length() > 120) {
                r = r.substring(0, 120);
            }
            String scheduleText = slotText.isEmpty() ? newText : (newText + " " + slotText);

            if (notificationSender != null) {
                notificationSender.sendInAppTemplate(memberId,
                        "ORDER_RESCHEDULE",
                        varsOf("oldDate", oldText, "newDate", newText, "newSlot", slotText, "reason", r),
                        "ORDER",
                        "预约已改期",
                        "您的预约已改期，原日期：" + oldText + "，新安排：" + scheduleText + (r.isEmpty() ? "。" : "。原因：" + r),
                        "ORDER_DETAIL",
                        orderId,
                        null);
                return;
            }

            MemberMessage message = new MemberMessage();
            message.setMemberId(memberId);
            message.setCategory("ORDER");
            message.setTitle("预约已改期");
            message.setContent("您的预约已改期，原日期：" + oldText + "，新安排：" + scheduleText + (r.isEmpty() ? "。" : "。原因：" + r));
            message.setLinkType("ORDER_DETAIL");
            message.setLinkId(orderId);
            message.setIsRead(0);
            memberMessageDao.insert(message);
        } catch (Exception ignored) {
        }
    }

    private Map<String, Object> varsOf(Object... kv) {
        Map<String, Object> vars = new HashMap<>();
        if (kv == null) {
            return vars;
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object k = kv[i];
            Object v = kv[i + 1];
            if (k == null) {
                continue;
            }
            String key = String.valueOf(k).trim();
            if (key.isEmpty()) {
                continue;
            }
            vars.put(key, v == null ? "" : v);
        }
        return vars;
    }

    private String buildOrderLockKey(String telephone, String orderDate, Object setmealId) {
        String tel = telephone == null ? "" : telephone.trim();
        String date = orderDate == null ? "" : orderDate.trim();
        String sid = setmealId == null ? "" : String.valueOf(setmealId).trim();
        return "LOCK:ORDER:" + tel + ":" + date + ":" + sid;
    }

    private String tryAcquireLock(Jedis jedis, String lockKey, int ttlSeconds) {
        if (jedis == null) {
            return null;
        }
        String key = lockKey == null ? "" : lockKey.trim();
        if (key.isEmpty()) {
            return null;
        }
        int seconds = ttlSeconds <= 0 ? 15 : ttlSeconds;
        String token = UUID.randomUUID().toString();
        String result = jedis.set(key, token, "NX", "EX", seconds);
        if (result != null && "OK".equalsIgnoreCase(result.trim())) {
            return token;
        }
        return null;
    }

    private void releaseLock(Jedis jedis, String lockKey, String token) {
        if (jedis == null || token == null) {
            return;
        }
        String key = lockKey == null ? "" : lockKey.trim();
        if (key.isEmpty()) {
            return;
        }
        String script = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";
        try {
            jedis.eval(script, Collections.singletonList(key), Collections.singletonList(token));
        } catch (Exception ignored) {
        }
    }

    private void sendMemberEmailAsync(String recipientEmail,
                                      Integer memberId,
                                      String templateCode,
                                      Map<String, Object> variables,
                                      String defaultTitle,
                                      String defaultContent) {
        try {
            if (notificationSender == null) {
                return;
            }
            String email = recipientEmail == null ? "" : recipientEmail.trim();
            if (email.isEmpty() && memberId != null && memberDao != null) {
                try {
                    Member m = memberDao.findMemberById(memberId);
                    email = m == null ? "" : (m.getEmail() == null ? "" : m.getEmail().trim());
                } catch (Exception ignored) {
                }
            }
            if (email.isEmpty()) {
                return;
            }
            notificationSender.sendEmailTemplate(email, memberId, templateCode, variables, defaultTitle, defaultContent);
        } catch (Exception ex) {
            log.warn("send member email notification skipped: memberId={}, templateCode={}", memberId, templateCode, ex);
        }
    }

    private void sendMemberSmsAsync(String phoneNumber,
                                    Integer memberId,
                                    String templateCode,
                                    Map<String, Object> variables,
                                    String defaultContent) {
        try {
            if (notificationSender == null) {
                return;
            }
            String phone = phoneNumber == null ? "" : phoneNumber.trim();
            if (phone.isEmpty() && memberId != null && memberDao != null) {
                try {
                    Member m = memberDao.findMemberById(memberId);
                    if (m != null) {
                        phone = m.getPhoneNumber() == null ? "" : m.getPhoneNumber().trim();
                        if (phone.isEmpty()) {
                            phone = m.getEmail() == null ? "" : m.getEmail().trim();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            if (!isValidPhone(phone)) {
                return;
            }
            notificationSender.sendSmsTemplate(phone, memberId, templateCode, variables, defaultContent);
        } catch (Exception ex) {
            log.warn("send member sms notification skipped: memberId={}, templateCode={}", memberId, templateCode, ex);
        }
    }

    private boolean isValidPhone(String phone) {
        if (phone == null) {
            return false;
        }
        String p = phone.trim();
        if (p.length() < 6 || p.length() > 20) {
            return false;
        }
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Integer) {
            return (Integer) value;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private String summarizeOrderPayload(Map dataMap) {
        if (dataMap == null || dataMap.isEmpty()) {
            return "{}";
        }
        Map<String, Object> summary = new HashMap<>();
        summary.put("telephone", maskAccount(dataMap.get("telephone")));
        summary.put("orderDate", safePayloadText(dataMap.get("orderDate")));
        summary.put("setmealId", safePayloadText(dataMap.get("setmealId")));
        summary.put("addressId", safePayloadText(dataMap.get("addressId")));
        summary.put("patientName", safePayloadText(dataMap.get("patientName")));
        return summary.toString();
    }

    private String safePayloadText(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).trim();
        return text.length() > 64 ? text.substring(0, 64) : text;
    }

    private String maskAccount(Object value) {
        String text = safePayloadText(value);
        if (text.isEmpty()) {
            return "";
        }
        if (text.length() <= 6) {
            return text;
        }
        return text.substring(0, 3) + "***" + text.substring(text.length() - 3);
    }

    @Override
    public List<Order> findByMemberIdWithCondition(Integer memberId) {
        return orderDao.findByMemberIdWithCondition(memberId);
    }

    @Override
    public List<Map> findAll4OrderAndSetmeal(Integer memberId) {
        return orderDao.findAll4OrderAndSetmeal(memberId);
    }

    @Override
    public List<Map> findSetmealByIdAndDate(Integer memberId, String startDate, String endDate, String setmealName) {
        if (setmealName != null && setmealName.length() > 0) {
            setmealName = "%" + setmealName + "%";
            return orderDao.findSetmealByIdAndDate(memberId, startDate, endDate, setmealName);
        } else {
            return orderDao.findSetmealByIdAndDateWithoutName(memberId, startDate, endDate);
        }
    }

    @Override
    public Map findAllDataByOrderId(Integer orderId) {
        return orderDao.findAllDataByOrderId(orderId);
    }

    @Override
    public PageResult findByPageAndCondition(Conditions conditions) {
        Integer currentPage = conditions.getCurrentPage();
        Integer pageSize = conditions.getPageSize();
        String queryString = conditions.getQueryString();
        Date[] queryDate = conditions.getQueryDate();
        String queryOrderStatus = conditions.getQueryOrderStatus();
        String queryOrderType = conditions.getQueryOrderType();

        PageHelper.startPage(currentPage, pageSize);
        Date startDate = null;
        Date endDate = null;
        if (queryDate != null && queryDate.length > 0) {
            startDate = queryDate[0];
            endDate = queryDate[1];
        }
        Page page = orderDao.findByPageAndCondition(queryString,
                startDate,
                endDate,
                queryOrderStatus,
                queryOrderType,
                conditions.getInstitutionIds());
        long total = page.getTotal();
        List result = page.getResult();
        return new PageResult(total, result);
    }

    @Override
    public Map findOrderById(Integer id) {
        return orderDao.findOrderById1(id);
    }

    @Override
    public List<Integer> findSetmealIdsByOrderId(Integer id) {
        return orderDao.findSetmealIdsByOrderId(id);
    }

    // 后台电话预约（同步接入 Redis+Lua 原子预扣 + MySQL 乐观条件更新兜底）
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result addPhoneOrder(Map map) throws Exception {
        String orderDate = map == null ? null : (String) map.get("orderDate");
        if (orderDate == null || orderDate.trim().isEmpty()) {
            return new Result(false, MessageConstant.SELECTED_DATE_CANNOT_ORDER);
        }
        orderDate = orderDate.trim();
        Date date = DateUtils.parseString2Date(orderDate);
        OrderSetting orderSetting = orderSettingDao.findByOrderDate(date);
        if (orderSetting == null || orderSetting.getNumber() <= 0) {
            return new Result(false, MessageConstant.SELECTED_DATE_CANNOT_ORDER);
        }

        String telephone = map == null ? null : (String) map.get("phoneNumber");
        telephone = telephone == null ? "" : telephone.trim();
        if (telephone.isEmpty()) {
            return new Result(false, "手机号不能为空");
        }

        Object setmealIdObj = map.get("setmealId");
        Integer setmealId;
        try {
            setmealId = Integer.parseInt(String.valueOf(setmealIdObj));
        } catch (Exception ignored) {
            return new Result(false, "setmealId不能为空");
        }

        BookingInventoryGuard guard = inventoryGuard();
        String lockKey = buildOrderLockKey(telephone, orderDate, setmealId);
        String lockToken = null;
        boolean redisPreDeducted = false;
        boolean committed = false;
        final Date finalDate = date;
        try {
            if (jedisPool != null) {
                lockToken = tryAcquireLockShort(lockKey, 15);
                if (lockToken == null) {
                    return new Result(false, "请勿重复提交");
                }
            }

            Member member = findOrCreateMember(telephone, map);
            if (hasActiveDuplicateOrder(member.getId(), date, setmealId)) {
                return new Result(false, MessageConstant.HAS_ORDERED);
            }

            BookingInventoryGuard.PreDeductResult pre = guard.preDeductStock(orderDate, () -> queryDbRemaining(finalDate));
            if (pre == BookingInventoryGuard.PreDeductResult.SOLD_OUT) {
                return new Result(false, MessageConstant.ORDER_FULL);
            }
            redisPreDeducted = (pre == BookingInventoryGuard.PreDeductResult.DEDUCTED);

            int reserved = orderSettingDao.incReservationsByOrderDate(date);
            if (reserved <= 0) {
                guard.syncStock(orderDate, 0);
                redisPreDeducted = false;
                return new Result(false, MessageConstant.ORDER_FULL);
            }

            Order order = new Order();
            order.setMemberId(member.getId());
            order.setOrderDate(date);
            order.setOrderType((String) map.get("orderType"));
            order.setOrderStatus(Order.ORDERSTATUS_NO);
            order.setSetmealId(setmealId);
            order.setAddress_id((Integer) map.get("addressId"));
            order.setAppointmentSlot(resolveAppointmentSlot(map.get("appointmentSlot"), orderDate, order.getAddress_id()));
            order.setAppointmentCode(buildAppointmentCode(date));
            orderDao.add(order);
            committed = true;

            return new Result(true, MessageConstant.ORDER_SUCCESS, order.getId());
        } catch (Exception ex) {
            markRollbackOnlySafe();
            throw ex;
        } finally {
            if (redisPreDeducted && !committed) {
                guard.releaseStock(orderDate, orderSetting.getNumber());
            }
            releaseLockShort(lockKey, lockToken);
        }
    }

    @Override
    public void edit(Integer setmealId, Map map) {
        String name = (String) map.get("name");
        String phoneNumber = (String) map.get("phoneNumber");
        memberDao.updateByOrder(name, phoneNumber);

        Order order = new Order();
        String orderDate = (String) map.get("orderDate");
        try {
            order.setOrderDate(DateUtils.parseString2Date(orderDate));
        } catch (Exception e) {
            e.printStackTrace();
        }
        order.setOrderType((String) map.get("orderType"));
        order.setOrderStatus((String) map.get("orderStatus"));
        order.setId((Integer) map.get("orderId"));
        order.setSetmealId(setmealId);
        order.setAddress_id((Integer) map.get("addressId"));
        order.setAppointmentSlot((String) map.get("appointmentSlot"));
        order.setAppointmentCode((String) map.get("appointmentCode"));
        orderDao.update(order);
    }

    @Override
    public void delete(Integer id) {
        orderDao.delete(id);
    }

    @Override
    public void statusEdit(Integer id) {
        Order order = orderDao.findOrderStatesById(id);
        if (order == null || order.getOrderStatus() == null) {
            return;
        }
        if ("已取消".equals(order.getOrderStatus())) {
            return;
        }
        if (order.getOrderStatus().equals("已到诊")) {
            orderDao.editStatus(id);
        } else {
            orderDao.editStatusTo(id);
        }
    }

    @Override
    public Order findHealtMessageById(Integer id) {
        return orderDao.findHealtMessageById(id);
    }

    @Override
    public void statusEdit(Integer orderStatusId, Integer orderId) {
        String orderStatus = null;
        if (orderStatusId == 0) {
            orderStatus = "已到诊";
        }
        orderDao.update1(orderStatus, orderId);
    }

    @Override
    public PageResult findLookedPage(Conditions conditions) {
        Integer currentPage = conditions.getCurrentPage();
        Integer pageSize = conditions.getPageSize();
        String queryString = conditions.getQueryString();
        Date[] queryDate = conditions.getQueryDate();
        String queryOrderStatus = conditions.getQueryOrderStatus();
        String queryOrderType = conditions.getQueryOrderType();

        PageHelper.startPage(currentPage, pageSize);
        Date startDate = null;
        Date endDate = null;
        if (queryDate != null && queryDate.length > 0) {
            startDate = queryDate[0];
            endDate = queryDate[1];
        }
        Page page = orderDao.findLookedPage(queryString,
                startDate,
                endDate,
                queryOrderStatus,
                queryOrderType,
                conditions.getInstitutionIds());
        long total = page.getTotal();
        List result = page.getResult();
        return new PageResult(total, result);
    }

    @Override
    public List<Map> findCheckedOrderAndSetMeal(Integer memberId) {
        return orderDao.findCheckedOrderAndSetMeal(memberId);
    }
}
