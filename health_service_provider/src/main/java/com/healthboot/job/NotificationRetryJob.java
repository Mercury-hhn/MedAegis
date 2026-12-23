package com.healthboot.job;

import com.healthboot.dao.MessageSendLogDao;
import com.healthboot.service.impl.NotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class NotificationRetryJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationRetryJob.class);
    private static final int MAX_RETRY_COUNT = 3;
    private static final int MIN_INTERVAL_MINUTES = 15;
    private static final int RETRY_BATCH_SIZE = 20;

    @Autowired(required = false)
    private MessageSendLogDao messageSendLogDao;

    @Autowired(required = false)
    private NotificationSender notificationSender;

    @Scheduled(cron = "0 0/15 * * * ?")
    public void retryFailedNotifications() {
        if (messageSendLogDao == null || notificationSender == null) {
            return;
        }
        retryByChannel("EMAIL");
        retryByChannel("SMS");
    }

    private void retryByChannel(String channel) {
        List<Integer> logIds = messageSendLogDao.findNeedRetryIds(channel, MAX_RETRY_COUNT, MIN_INTERVAL_MINUTES, RETRY_BATCH_SIZE);
        if (logIds == null) {
            logIds = Collections.emptyList();
        }
        for (Integer logId : logIds) {
            if (logId == null) {
                continue;
            }
            try {
                if ("EMAIL".equalsIgnoreCase(channel)) {
                    notificationSender.retryEmailSendLog(logId);
                } else if ("SMS".equalsIgnoreCase(channel)) {
                    notificationSender.retrySmsSendLog(logId);
                }
            } catch (Exception ex) {
                LOGGER.warn("notification retry failed, channel={}, logId={}, message={}", channel, logId, ex.getMessage());
            }
        }
    }
}
