package com.healthboot.service.impl;

import com.healthboot.booking.BookingDelayQueueHelper;
import com.healthboot.booking.BookingInventoryGuard;
import com.healthboot.dao.OrderDao;
import com.healthboot.dao.OrderSettingDao;
import com.healthboot.dao.StockReconcileLogDao;
import com.healthboot.dto.StockReconcileReportDto;
import com.healthboot.entity.Result;
import com.healthboot.observability.HealthMetricsRecorder;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.pojo.StockReconcileLog;
import com.healthboot.service.OrderService;
import com.healthboot.utils.DateUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import redis.clients.jedis.JedisPool;

import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 高并发预约库存定时对账自愈与超时号源延迟释放服务：
 * 1. 定期对比 MySQL 实际有效订单数、t_ordersetting.reservations 与 Redis ORDER:STOCK:<date> 余量；
 * 2. 发现 DB 或 Redis 漂移时自动以 MySQL 事实源校准修复并记录 t_stock_reconcile_log；
 * 3. 周期消费 Redis ZSET 延迟队列（Lua 原子拉取），自动取消到期未确认预约并归还号源。
 */
@Service
public class BookingStockReconcilerService {

    private static final Logger log = LoggerFactory.getLogger(BookingStockReconcilerService.class);
    public static final int DEFAULT_HORIZON_DAYS = 14;

    @Autowired(required = false)
    private OrderSettingDao orderSettingDao;

    @Autowired(required = false)
    private OrderDao orderDao;

    @Autowired(required = false)
    private StockReconcileLogDao stockReconcileLogDao;

    @Autowired(required = false)
    private JedisPool jedisPool;

    @Lazy
    @Autowired(required = false)
    private OrderService orderService;

    public void setOrderSettingDao(OrderSettingDao orderSettingDao) {
        this.orderSettingDao = orderSettingDao;
    }

    public void setOrderDao(OrderDao orderDao) {
        this.orderDao = orderDao;
    }

    public void setStockReconcileLogDao(StockReconcileLogDao stockReconcileLogDao) {
        this.stockReconcileLogDao = stockReconcileLogDao;
    }

    public void setJedisPool(JedisPool jedisPool) {
        this.jedisPool = jedisPool;
    }

    public void setOrderService(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelay = 60000L, initialDelay = 20000L)
    public void scheduledReconcile() {
        try {
            StockReconcileReportDto report = reconcileRange(DEFAULT_HORIZON_DAYS, true);
            if (report.getDriftCount() > 0) {
                log.warn("Booking stock reconcile detected {} drift(s), repaired={}",
                        report.getDriftCount(), report.getRepairedCount());
            }
        } catch (Exception ex) {
            log.debug("Scheduled booking stock reconcile skipped: {}", ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 15000L, initialDelay = 15000L)
    public void scheduledConsumeExpiredOrders() {
        try {
            int released = processExpiredUnconfirmedOrders(System.currentTimeMillis(), 50);
            if (released > 0) {
                log.info("Auto-released {} expired unconfirmed booking(s)", released);
            }
        } catch (Exception ex) {
            log.debug("Scheduled expired booking consumer skipped: {}", ex.getMessage());
        }
    }

    public StockReconcileReportDto reconcileRange(int horizonDays, boolean repairDbDrift) {
        int days = horizonDays <= 0 ? DEFAULT_HORIZON_DAYS : Math.min(horizonDays, 90);
        Date start = startOfToday();
        Calendar cal = Calendar.getInstance();
        cal.setTime(start);
        cal.add(Calendar.DAY_OF_MONTH, days);
        Date end = cal.getTime();
        return reconcileBetween(start, end, repairDbDrift);
    }

    public StockReconcileReportDto reconcileBetween(Date startDate, Date endDate, boolean repairDbDrift) {
        StockReconcileReportDto report = new StockReconcileReportDto();
        if (orderSettingDao == null) {
            return report;
        }
        List<OrderSetting> settings = orderSettingDao.findByDateRange(startDate, endDate);
        if (settings == null || settings.isEmpty()) {
            return report;
        }
        BookingInventoryGuard guard = new BookingInventoryGuard(jedisPool);
        for (OrderSetting setting : settings) {
            if (setting == null || setting.getOrderDate() == null) {
                continue;
            }
            reconcileSingle(setting, guard, repairDbDrift, report);
        }
        return report;
    }

    public StockReconcileReportDto reconcileSingleDate(Date orderDate, boolean repairDbDrift) {
        StockReconcileReportDto report = new StockReconcileReportDto();
        if (orderSettingDao == null || orderDate == null) {
            return report;
        }
        OrderSetting setting = orderSettingDao.findByOrderDate(orderDate);
        if (setting == null) {
            return report;
        }
        reconcileSingle(setting, new BookingInventoryGuard(jedisPool), repairDbDrift, report);
        return report;
    }

    private void reconcileSingle(OrderSetting setting,
                                 BookingInventoryGuard guard,
                                 boolean repairDbDrift,
                                 StockReconcileReportDto report) {
        Date orderDate = setting.getOrderDate();
        String dateStr;
        try {
            dateStr = DateUtils.parseDate2String(orderDate);
        } catch (Exception ex) {
            return;
        }

        report.setScannedDates(report.getScannedDates() + 1);
        int capacity = Math.max(0, setting.getNumber());
        int dbReservations = Math.max(0, setting.getReservations());
        int activeOrders = orderDao == null ? dbReservations : Math.max(0, orderDao.countActiveOrdersByDate(orderDate));

        String driftType = StockReconcileLog.DRIFT_NONE;
        boolean repaired = false;
        StringBuilder detail = new StringBuilder();

        int effectiveReservations = dbReservations;
        if (orderDao != null && activeOrders != dbReservations) {
            driftType = StockReconcileLog.DRIFT_DB_RESERVATION_DRIFT;
            report.setDbDriftCount(report.getDbDriftCount() + 1);
            detail.append("DB reservations=").append(dbReservations).append(" != activeOrders=").append(activeOrders);
            if (repairDbDrift) {
                effectiveReservations = Math.min(capacity, activeOrders);
                OrderSetting patch = new OrderSetting();
                patch.setOrderDate(orderDate);
                patch.setReservations(effectiveReservations);
                orderSettingDao.editReservationsByOrderDate(patch);
                repaired = true;
                detail.append(" -> repaired DB to ").append(effectiveReservations);
            }
        }

        int expectedRemaining = Math.max(0, capacity - effectiveReservations);
        Integer redisBefore = guard.getCachedStock(dateStr);
        int redisAfter = expectedRemaining;

        if (jedisPool != null) {
            if (redisBefore == null) {
                if (StockReconcileLog.DRIFT_NONE.equals(driftType)) {
                    driftType = StockReconcileLog.DRIFT_REDIS_MISSING;
                }
                report.setRedisMissingCount(report.getRedisMissingCount() + 1);
                guard.syncStock(dateStr, expectedRemaining);
                repaired = true;
                if (detail.length() > 0) {
                    detail.append("; ");
                }
                detail.append("Redis stock key missing -> synced ").append(expectedRemaining);
            } else if (!redisBefore.equals(expectedRemaining)) {
                if (StockReconcileLog.DRIFT_NONE.equals(driftType)) {
                    driftType = StockReconcileLog.DRIFT_REDIS_DRIFT;
                }
                report.setRedisDriftCount(report.getRedisDriftCount() + 1);
                guard.syncStock(dateStr, expectedRemaining);
                repaired = true;
                if (detail.length() > 0) {
                    detail.append("; ");
                }
                detail.append("Redis before=").append(redisBefore)
                        .append(" != expected=").append(expectedRemaining)
                        .append(" -> synced ").append(expectedRemaining);
            }
        }

        boolean hasDrift = !StockReconcileLog.DRIFT_NONE.equals(driftType);
        if (hasDrift) {
            report.setDriftCount(report.getDriftCount() + 1);
            if (repaired) {
                report.setRepairedCount(report.getRepairedCount() + 1);
            }
            HealthMetricsRecorder.recordStockReconcileDriftSafe(driftType, repaired);
            persistReconcileLog(orderDate, capacity, dbReservations, activeOrders, redisBefore, redisAfter, driftType, repaired, detail.toString());
        }

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("orderDate", dateStr);
        item.put("capacity", capacity);
        item.put("dbReservations", dbReservations);
        item.put("activeOrders", activeOrders);
        item.put("redisBefore", redisBefore);
        item.put("redisAfter", redisAfter);
        item.put("driftType", driftType);
        item.put("repaired", repaired);
        item.put("detail", detail.toString());
        report.getItems().add(item);
    }

    private void persistReconcileLog(Date orderDate,
                                     int capacity,
                                     int dbReservations,
                                     int activeOrders,
                                     Integer redisBefore,
                                     int redisAfter,
                                     String driftType,
                                     boolean repaired,
                                     String detail) {
        if (stockReconcileLogDao == null) {
            return;
        }
        try {
            StockReconcileLog entry = new StockReconcileLog();
            entry.setOrderDate(orderDate);
            entry.setCapacityNumber(capacity);
            entry.setDbReservations(dbReservations);
            entry.setActiveOrderCount(activeOrders);
            entry.setRedisBefore(redisBefore);
            entry.setRedisAfter(redisAfter);
            entry.setDriftType(driftType);
            entry.setRepaired(repaired ? 1 : 0);
            entry.setDetail(detail != null && detail.length() > 250 ? detail.substring(0, 250) : detail);
            stockReconcileLogDao.insert(entry);
        } catch (Exception ignored) {
        }
    }

    /**
     * 消费 Redis ZSET 到期的未确认预约单，自动取消并释放库存。
     */
    public int processExpiredUnconfirmedOrders(long nowEpochMs, int batchSize) {
        if (jedisPool == null || orderService == null) {
            return 0;
        }
        BookingDelayQueueHelper delayQueue = new BookingDelayQueueHelper(jedisPool);
        List<String> dueItems = delayQueue.pollDueItems(nowEpochMs, batchSize);
        if (dueItems == null || dueItems.isEmpty()) {
            return 0;
        }
        int released = 0;
        for (String token : dueItems) {
            if (token == null || !token.contains(":")) {
                continue;
            }
            String[] parts = token.split(":", 2);
            try {
                Integer orderId = Integer.valueOf(parts[0].trim());
                Integer memberId = Integer.valueOf(parts[1].trim());
                Result res = orderService.cancelExpiredOrder(orderId, memberId);
                if (res != null && res.isFlag()) {
                    released++;
                }
            } catch (Exception ex) {
                log.warn("Failed to process expired booking token={}: {}", token, ex.getMessage());
            }
        }
        return released;
    }

    private Date startOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}
