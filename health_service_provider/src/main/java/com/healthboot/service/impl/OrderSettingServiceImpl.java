package com.healthboot.service.impl;

import com.healthboot.booking.BookingInventoryGuard;
import com.healthboot.dao.OrderSettingDao;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.service.OrderSettingService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import redis.clients.jedis.JedisPool;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class OrderSettingServiceImpl implements OrderSettingService {
    @Autowired
    private OrderSettingDao orderSettingDao;

    @Autowired(required = false)
    private JedisPool jedisPool;

    // 存储日期和对应的最大预约人数
    @Override
    public void add(List<OrderSetting> orderSettings) throws ParseException {
        if (orderSettings != null && orderSettings.size() > 0) {
            BookingInventoryGuard guard = jedisPool == null ? null : new BookingInventoryGuard(jedisPool);
            for (OrderSetting orderSetting : orderSettings) {
                SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd");
                String format = simpleDateFormat.format(orderSetting.getOrderDate());
                OrderSetting countByOrderDate = orderSettingDao.findCountByOrderDate(format);
                if (countByOrderDate != null && countByOrderDate.getNumber() > 0) {
                    orderSetting.setOrderDate(simpleDateFormat.parse(format));
                    orderSettingDao.undate(orderSetting);
                } else {
                    orderSettingDao.add(orderSetting);
                }
                syncRedisStock(guard, format);
            }
        }
    }

    // 根据月份查询预约数据
    @Override
    public List<Map> getOrderSettingByMonth(String date) {
        ensureDemoScheduleIfMissing(date);
        Map<String, String> map = buildMonthRange(date);
        List<OrderSetting> orderSettings = orderSettingDao.getOrderSettingByMonth(map);
        List<Map> result = new ArrayList<>();
        if (orderSettings != null && orderSettings.size() > 0) {
            for (OrderSetting orderSetting : orderSettings) {
                Map<String, Object> data = new HashMap<>();
                data.put("date", orderSetting.getOrderDate().getDate());
                data.put("number", orderSetting.getNumber());
                data.put("reservations", orderSetting.getReservations());
                result.add(data);
            }
        }
        return result;
    }

    private void ensureDemoScheduleIfMissing(String monthText) {
        if (monthText == null || monthText.trim().isEmpty()) {
            return;
        }
        try {
            SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy-MM");
            monthFormat.setLenient(false);
            Date monthDate = monthFormat.parse(monthText.trim());

            Calendar currentMonth = Calendar.getInstance();
            currentMonth.set(Calendar.DAY_OF_MONTH, 1);
            currentMonth.set(Calendar.HOUR_OF_DAY, 0);
            currentMonth.set(Calendar.MINUTE, 0);
            currentMonth.set(Calendar.SECOND, 0);
            currentMonth.set(Calendar.MILLISECOND, 0);

            Calendar targetMonth = Calendar.getInstance();
            targetMonth.setTime(monthDate);
            targetMonth.set(Calendar.DAY_OF_MONTH, 1);
            targetMonth.set(Calendar.HOUR_OF_DAY, 0);
            targetMonth.set(Calendar.MINUTE, 0);
            targetMonth.set(Calendar.SECOND, 0);
            targetMonth.set(Calendar.MILLISECOND, 0);

            if (targetMonth.before(currentMonth)) {
                return;
            }

            Map<String, String> range = buildMonthRange(monthText);
            List<OrderSetting> existing = orderSettingDao.getOrderSettingByMonth(range);
            if (existing != null && !existing.isEmpty()) {
                return;
            }

            Calendar cursor = Calendar.getInstance();
            cursor.setTime(targetMonth.getTime());
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            List<OrderSetting> defaults = new ArrayList<>();
            while (cursor.get(Calendar.MONTH) == targetMonth.get(Calendar.MONTH)
                    && cursor.get(Calendar.YEAR) == targetMonth.get(Calendar.YEAR)) {
                if (!cursor.before(today)) {
                    Date orderDate = cursor.getTime();
                    int dayOfWeek = cursor.get(Calendar.DAY_OF_WEEK);
                    int capacity = (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) ? 8 : 15;
                    OrderSetting orderSetting = new OrderSetting();
                    orderSetting.setOrderDate(orderDate);
                    orderSetting.setNumber(capacity);
                    orderSetting.setReservations(0);
                    defaults.add(orderSetting);
                }
                cursor.add(Calendar.DAY_OF_MONTH, 1);
            }

            if (!defaults.isEmpty()) {
                add(defaults);
            }
        } catch (Exception ignored) {
        }
    }

    private Map<String, String> buildMonthRange(String monthText) {
        Map<String, String> range = new HashMap<>();
        if (monthText == null || monthText.trim().isEmpty()) {
            range.put("begain", "1970-01-01");
            range.put("end", "1970-01-31");
            return range;
        }
        try {
            SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy-MM");
            monthFormat.setLenient(false);
            Date monthDate = monthFormat.parse(monthText.trim());
            Calendar beginCal = Calendar.getInstance();
            beginCal.setTime(monthDate);
            beginCal.set(Calendar.DAY_OF_MONTH, 1);
            Calendar endCal = Calendar.getInstance();
            endCal.setTime(monthDate);
            endCal.set(Calendar.DAY_OF_MONTH, endCal.getActualMaximum(Calendar.DAY_OF_MONTH));

            SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd");
            range.put("begain", dayFormat.format(beginCal.getTime()));
            range.put("end", dayFormat.format(endCal.getTime()));
            return range;
        } catch (Exception ignored) {
            String month = monthText.trim();
            String[] parts = month.split("-");
            if (parts.length == 2) {
                try {
                    int year = Integer.parseInt(parts[0]);
                    int monthValue = Integer.parseInt(parts[1]);
                    if (monthValue >= 1 && monthValue <= 12) {
                        Calendar beginCal = Calendar.getInstance();
                        beginCal.clear();
                        beginCal.set(year, monthValue - 1, 1);
                        Calendar endCal = (Calendar) beginCal.clone();
                        endCal.set(Calendar.DAY_OF_MONTH, endCal.getActualMaximum(Calendar.DAY_OF_MONTH));

                        SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd");
                        range.put("begain", dayFormat.format(beginCal.getTime()));
                        range.put("end", dayFormat.format(endCal.getTime()));
                        return range;
                    }
                } catch (Exception ignoredAgain) {
                }
            }
            range.put("begain", month + "-01");
            range.put("end", month + "-28");
            return range;
        }
    }

    // 根据日期修改预约信息并同步校准 Redis 剩余库存
    @Override
    public void editOrderSettingByDate(OrderSetting orderSetting) throws ParseException {
        Date orderDate = orderSetting.getOrderDate();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd");
        String format = simpleDateFormat.format(orderDate);
        OrderSetting countByOrderDate = orderSettingDao.findCountByOrderDate(format);
        if (countByOrderDate != null && countByOrderDate.getNumber() > 0) {
            orderSetting.setOrderDate(simpleDateFormat.parse(format));
            orderSettingDao.undate(orderSetting);
        } else {
            orderSettingDao.add(orderSetting);
        }
        if (jedisPool != null) {
            syncRedisStock(new BookingInventoryGuard(jedisPool), format);
        }
    }

    private void syncRedisStock(BookingInventoryGuard guard, String dateText) {
        if (guard == null || dateText == null || dateText.trim().isEmpty()) {
            return;
        }
        try {
            OrderSetting latest = orderSettingDao.findCountByOrderDate(dateText.trim());
            if (latest != null) {
                int remain = Math.max(0, latest.getNumber() - latest.getReservations());
                guard.syncStock(dateText.trim(), remain);
            }
        } catch (Exception ignored) {
        }
    }
}
