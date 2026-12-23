-- Health Boot V3.0 Migration (Phase V3-2)
-- Date: 2026-12-23
-- Purpose: Transactional Outbox (t_outbox_event) and Booking Stock Reconciliation Log (t_stock_reconcile_log)

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `t_outbox_event` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `event_key` varchar(128) NOT NULL COMMENT '幂等事件唯一键（如 ORDER_CREATED:1001）',
    `aggregate_type` varchar(32) NOT NULL COMMENT '聚合类型（ORDER / AI_AUDIT 等）',
    `aggregate_id` varchar(64) NOT NULL COMMENT '聚合ID',
    `event_type` varchar(64) NOT NULL COMMENT '事件类型（ORDER_CREATED / ORDER_CANCELLED / ORDER_RESCHEDULED / ORDER_TIMEOUT_RELEASED）',
    `payload` text NOT NULL COMMENT 'JSON 事件载荷',
    `trace_id` varchar(64) NULL COMMENT '全链路 TraceId',
    `status` varchar(16) NOT NULL DEFAULT 'NEW' COMMENT 'NEW / PROCESSING / SENT / RETRY / DEAD',
    `retry_count` int NOT NULL DEFAULT 0 COMMENT '已重试次数',
    `max_retries` int NOT NULL DEFAULT 5 COMMENT '最大重试次数',
    `next_retry_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下次可调度重试时间',
    `last_error` varchar(255) NULL COMMENT '最近一次失败原因',
    `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `sent_time` datetime NULL COMMENT '成功投递时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_outbox_event_key` (`event_key`),
    KEY `idx_outbox_status_retry` (`status`, `next_retry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事务性本地消息表（Transactional Outbox）';

CREATE TABLE IF NOT EXISTS `t_stock_reconcile_log` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `order_date` date NOT NULL COMMENT '核对的预约日期',
    `capacity_number` int NOT NULL DEFAULT 0 COMMENT '号源总容量',
    `db_reservations` int NOT NULL DEFAULT 0 COMMENT 't_ordersetting.reservations 值',
    `active_order_count` int NOT NULL DEFAULT 0 COMMENT 't_order 实际有效订单数（排除已取消）',
    `redis_before` int NULL COMMENT '对账前 Redis 剩余号源（NULL 表示键不存在）',
    `redis_after` int NOT NULL DEFAULT 0 COMMENT '对账后 Redis 剩余号源',
    `drift_type` varchar(32) NOT NULL DEFAULT 'NONE' COMMENT 'NONE / REDIS_MISSING / REDIS_DRIFT / DB_RESERVATION_DRIFT',
    `repaired` tinyint NOT NULL DEFAULT 0 COMMENT '是否执行自动校准修复（0=否, 1=是）',
    `detail` varchar(255) NULL COMMENT '漂移诊断详情',
    `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '对账时间',
    PRIMARY KEY (`id`),
    KEY `idx_reconcile_date` (`order_date`, `created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='高并发预约 Redis/MySQL 库存对账与自愈审计日志';
