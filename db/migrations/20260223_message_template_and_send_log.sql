-- Health Boot migration
-- Date: 2026-02-23
-- Purpose: Notification templates + send log (A9: 通知与消息管理增强)

CREATE TABLE IF NOT EXISTS `t_message_template` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `code` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '模板编码（唯一）',
  `name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '模板名称',
  `category` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM/ORDER/REPORT/CONSULT',
  `channel` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'IN_APP' COMMENT 'IN_APP/EMAIL/BOTH',
  `title_tpl` varchar(128) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT '' COMMENT '标题模板',
  `content_tpl` varchar(1000) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '内容模板',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用 0否 1是',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_tpl_code`(`code`) USING BTREE,
  INDEX `idx_tpl_category`(`category`) USING BTREE,
  INDEX `idx_tpl_channel`(`channel`) USING BTREE,
  INDEX `idx_tpl_enabled`(`enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

CREATE TABLE IF NOT EXISTS `t_message_send_log` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `template_code` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '模板编码',
  `channel` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'IN_APP/EMAIL',
  `member_id` int(11) NULL DEFAULT NULL COMMENT '会员ID（站内消息）',
  `recipient` varchar(128) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '接收人（邮箱等）',
  `category` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT 'SYSTEM/ORDER/REPORT/CONSULT',
  `link_type` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT 'ORDER_DETAIL/REPORT_DETAIL/CONSULT_CENTER/URL',
  `link_id` int(11) NULL DEFAULT NULL COMMENT '关联ID',
  `link_url` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '跳转URL',
  `title` varchar(128) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '标题',
  `content` varchar(1000) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '内容',
  `status` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  `fail_reason` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '失败原因',
  `retry_count` int(11) NOT NULL DEFAULT 0 COMMENT '重试次数',
  `last_retry_time` datetime NULL DEFAULT NULL COMMENT '最后重试时间',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_log_member_time`(`member_id`, `created_time`) USING BTREE,
  INDEX `idx_log_status_time`(`status`, `created_time`) USING BTREE,
  INDEX `idx_log_tpl`(`template_code`) USING BTREE,
  INDEX `idx_log_channel`(`channel`) USING BTREE,
  CONSTRAINT `fk_sendlog_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

