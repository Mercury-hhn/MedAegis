package com.healthboot.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.healthboot.dao.OutboxEventDao;
import com.healthboot.observability.HealthMetricsRecorder;
import com.healthboot.observability.TraceIdContext;
import com.healthboot.pojo.OutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 事务性本地消息表（Transactional Outbox）中继服务：
 * - 写入侧与核心预约事务同库原子提交（INSERT IGNORE 保证 event_key 幂等）；
 * - 投递侧周期拉取到期事件，抢占 PROCESSING，失败按指数退避（5s -> 15s -> 45s -> 135s）重试直至 SENT 或 DEAD。
 */
@Service
public class OutboxEventRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventRelayService.class);
    public static final int DEFAULT_MAX_RETRIES = 5;
    private static final long BASE_BACKOFF_MS = 5000L;

    @FunctionalInterface
    public interface EventDispatcher {
        void dispatch(OutboxEvent event) throws Exception;
    }

    @Autowired(required = false)
    private OutboxEventDao outboxEventDao;

    @Autowired(required = false)
    private NotificationSender notificationSender;

    private EventDispatcher customDispatcher;

    public void setOutboxEventDao(OutboxEventDao outboxEventDao) {
        this.outboxEventDao = outboxEventDao;
    }

    public void setNotificationSender(NotificationSender notificationSender) {
        this.notificationSender = notificationSender;
    }

    public void setCustomDispatcher(EventDispatcher customDispatcher) {
        this.customDispatcher = customDispatcher;
    }

    /**
     * 在当前业务事务内原子写入 Outbox 事件。
     */
    public void recordEvent(String eventKey,
                            String aggregateType,
                            String aggregateId,
                            String eventType,
                            Map<String, Object> payload) {
        if (outboxEventDao == null || eventKey == null || eventKey.trim().isEmpty()) {
            return;
        }
        try {
            OutboxEvent event = new OutboxEvent();
            event.setEventKey(eventKey.trim());
            event.setAggregateType(aggregateType == null ? "ORDER" : aggregateType);
            event.setAggregateId(aggregateId == null ? "" : aggregateId);
            event.setEventType(eventType == null ? "UNKNOWN" : eventType);
            event.setPayload(payload == null ? "{}" : JSON.toJSONString(payload));
            event.setTraceId(TraceIdContext.get());
            event.setStatus(OutboxEvent.STATUS_NEW);
            event.setRetryCount(0);
            event.setMaxRetries(DEFAULT_MAX_RETRIES);
            event.setNextRetryTime(new Date());
            outboxEventDao.insertIgnore(event);
            HealthMetricsRecorder.recordOutboxEventSafe(event.getEventType(), "recorded");
        } catch (Exception ex) {
            log.warn("Record outbox event failed (key={}): {}", eventKey, ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 5000L, initialDelay = 10000L)
    public void scheduledRelay() {
        relayDueEvents(50);
    }

    /**
     * 拉取并投递一批到期事件，返回成功投递条数。
     */
    public int relayDueEvents(int batchSize) {
        return relayDueEvents(new Date(), batchSize);
    }

    public int relayDueEvents(Date now, int batchSize) {
        if (outboxEventDao == null) {
            return 0;
        }
        Date effectiveNow = now == null ? new Date() : now;
        int limit = batchSize <= 0 ? 50 : Math.min(batchSize, 200);
        List<OutboxEvent> dueList;
        try {
            dueList = outboxEventDao.findDueEvents(effectiveNow, limit);
        } catch (Exception ex) {
            log.debug("Outbox table poll skipped: {}", ex.getMessage());
            return 0;
        }
        if (dueList == null || dueList.isEmpty()) {
            return 0;
        }

        int sentCount = 0;
        for (OutboxEvent event : dueList) {
            if (event == null || event.getId() == null) {
                continue;
            }
            int claimed = outboxEventDao.claimForProcessing(event.getId());
            if (claimed <= 0) {
                continue;
            }
            String prevTrace = TraceIdContext.get();
            try {
                if (event.getTraceId() != null && !event.getTraceId().trim().isEmpty()) {
                    TraceIdContext.set(event.getTraceId());
                }
                dispatchEvent(event);
                outboxEventDao.markSent(event.getId(), effectiveNow);
                HealthMetricsRecorder.recordOutboxEventSafe(event.getEventType(), "sent");
                sentCount++;
            } catch (Exception ex) {
                int currentRetries = event.getRetryCount() == null ? 0 : event.getRetryCount();
                int nextRetries = currentRetries + 1;
                int maxRetries = event.getMaxRetries() == null || event.getMaxRetries() <= 0
                        ? DEFAULT_MAX_RETRIES : event.getMaxRetries();
                String err = truncate(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage(), 240);
                if (nextRetries >= maxRetries) {
                    outboxEventDao.markDead(event.getId(), nextRetries, err);
                    HealthMetricsRecorder.recordOutboxEventSafe(event.getEventType(), "dead");
                    log.error("Outbox event moved to DEAD after {} retries: key={}, err={}",
                            nextRetries, event.getEventKey(), err);
                } else {
                    long backoffMs = computeBackoffMs(nextRetries);
                    Date nextTime = new Date(effectiveNow.getTime() + backoffMs);
                    outboxEventDao.markRetry(event.getId(), nextRetries, nextTime, err);
                    HealthMetricsRecorder.recordOutboxEventSafe(event.getEventType(), "retry");
                    log.warn("Outbox event scheduled for RETRY #{}, next={}ms: key={}, err={}",
                            nextRetries, backoffMs, event.getEventKey(), err);
                }
            } finally {
                TraceIdContext.restore(prevTrace);
            }
        }
        return sentCount;
    }

    public static long computeBackoffMs(int retryAttempt) {
        int exp = Math.max(0, Math.min(retryAttempt - 1, 6));
        long mult = 1L;
        for (int i = 0; i < exp; i++) {
            mult *= 3L;
        }
        return BASE_BACKOFF_MS * mult;
    }

    private void dispatchEvent(OutboxEvent event) throws Exception {
        if (customDispatcher != null) {
            customDispatcher.dispatch(event);
            return;
        }
        JSONObject body = JSON.parseObject(event.getPayload());
        log.info("Outbox event delivered: type={}, key={}, aggregate={}:{}, payloadKeys={}",
                event.getEventType(), event.getEventKey(), event.getAggregateType(),
                event.getAggregateId(), body == null ? "[]" : body.keySet());
        // 对超时自动释放事件，通过站内消息通知会员
        if ("ORDER_TIMEOUT_RELEASED".equals(event.getEventType()) && notificationSender != null && body != null) {
            Integer memberId = body.getInteger("memberId");
            Integer orderId = body.getInteger("orderId");
            String orderDate = body.getString("orderDate");
            if (memberId != null) {
                notificationSender.sendInAppTemplate(
                        memberId,
                        "ORDER_CANCEL",
                        null,
                        "ORDER",
                        "预约超时自动释放提醒",
                        "您的预约（体检日期：" + (orderDate == null ? "-" : orderDate) + "）因超期未确认已自动释放号源。",
                        "ORDER_DETAIL",
                        orderId,
                        null
                );
            }
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
