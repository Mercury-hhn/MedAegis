package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.dao.MemberMessageDao;
import com.healthboot.dao.OrderDao;
import com.healthboot.entity.PageResult;
import com.healthboot.pojo.MemberMessage;
import com.healthboot.pojo.Order;
import com.healthboot.service.MessageService;
import com.healthboot.service.SystemSettingService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service(interfaceClass = MessageService.class)
@Transactional
public class MessageServiceImpl implements MessageService {

    private static final String REMINDER_DAYS_KEY = "MESSAGE_ORDER_REMINDER_DAYS";
    private static final String REMINDER_TEMPLATE_KEY = "MESSAGE_ORDER_REMINDER_TEMPLATE";
    private static final String DEFAULT_REMINDER_DAYS = "1";
    private static final String DEFAULT_REMINDER_TEMPLATE = "您预约的体检日期为${orderDate}（提前${days}天提醒），请合理安排时间提前到院体检。";

    @Autowired
    private MemberMessageDao memberMessageDao;

    @Autowired
    private OrderDao orderDao;

    @Autowired(required = false)
    private SystemSettingService systemSettingService;

    @Override
    public PageResult myList(Integer memberId, Integer page, Integer pageSize, Boolean onlyUnread, String category) {
        if (memberId == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        ensureUpcomingOrderReminders(memberId);
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<MemberMessage> pageData = memberMessageDao.findByPage(memberId, onlyUnread, category);
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public Integer unreadCount(Integer memberId, String category) {
        if (memberId == null) {
            return 0;
        }
        ensureUpcomingOrderReminders(memberId);
        Integer count = memberMessageDao.unreadCount(memberId, category);
        return count == null ? 0 : count;
    }

    @Override
    public void markRead(Integer memberId, Integer messageId) {
        if (memberId == null || messageId == null) {
            return;
        }
        memberMessageDao.markRead(memberId, messageId);
    }

    @Override
    public void markAllRead(Integer memberId, String category) {
        if (memberId == null) {
            return;
        }
        memberMessageDao.markAllRead(memberId, category);
    }

    @Override
    public int clearRead(Integer memberId, String category) {
        if (memberId == null) {
            return 0;
        }
        return memberMessageDao.deleteRead(memberId, category);
    }

    private void ensureUpcomingOrderReminders(Integer memberId) {
        try {
            List<Integer> reminderDays = loadReminderDays();
            if (reminderDays.isEmpty()) {
                return;
            }
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
            String template = loadReminderTemplate();
            for (Integer days : reminderDays) {
                Date targetDate = daysLaterDate(days);
                List<Order> orders = orderDao.findUpcomingOrdersForReminder(memberId, targetDate);
                if (orders == null || orders.isEmpty()) {
                    continue;
                }
                String title = days != null && days == 0 ? "预约当日提醒" : "预约提醒（提前" + days + "天）";
                for (Order order : orders) {
                    if (order == null || order.getId() == null) {
                        continue;
                    }
                    int exists = memberMessageDao.existsByMemberAndLink(memberId, "ORDER_DETAIL", order.getId(), title);
                    if (exists > 0) {
                        continue;
                    }

                    String dateText = order.getOrderDate() == null ? "" : df.format(order.getOrderDate());
                    MemberMessage message = new MemberMessage();
                    message.setMemberId(memberId);
                    message.setCategory("ORDER");
                    message.setTitle(title);
                    message.setContent(renderReminderContent(template, dateText, days));
                    message.setLinkType("ORDER_DETAIL");
                    message.setLinkId(order.getId());
                    message.setIsRead(0);
                    message.setReadTime(null);
                    memberMessageDao.insert(message);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private Date daysLaterDate(Integer days) {
        int safeDays = days == null ? 1 : Math.max(days, 0);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, safeDays);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private List<Integer> loadReminderDays() {
        String value = DEFAULT_REMINDER_DAYS;
        if (systemSettingService != null) {
            value = systemSettingService.getValue(REMINDER_DAYS_KEY, DEFAULT_REMINDER_DAYS);
        }
        if (!StringUtils.hasText(value)) {
            value = DEFAULT_REMINDER_DAYS;
        }
        String[] tokens = value.split("[,，\\s]+");
        Set<Integer> uniqueDays = new LinkedHashSet<>();
        for (String token : tokens) {
            if (!StringUtils.hasText(token)) {
                continue;
            }
            try {
                int day = Integer.parseInt(token.trim());
                if (day >= 0 && day <= 30) {
                    uniqueDays.add(day);
                }
            } catch (Exception ignored) {
            }
        }
        if (uniqueDays.isEmpty()) {
            uniqueDays.add(1);
        }
        return new ArrayList<>(uniqueDays);
    }

    private String loadReminderTemplate() {
        if (systemSettingService == null) {
            return DEFAULT_REMINDER_TEMPLATE;
        }
        String tpl = systemSettingService.getValue(REMINDER_TEMPLATE_KEY, DEFAULT_REMINDER_TEMPLATE);
        return StringUtils.hasText(tpl) ? tpl : DEFAULT_REMINDER_TEMPLATE;
    }

    private String renderReminderContent(String template, String orderDate, Integer days) {
        String text = StringUtils.hasText(template) ? template : DEFAULT_REMINDER_TEMPLATE;
        return text.replace("${orderDate}", orderDate == null ? "" : orderDate)
                .replace("${days}", String.valueOf(days == null ? 1 : days));
    }
}
