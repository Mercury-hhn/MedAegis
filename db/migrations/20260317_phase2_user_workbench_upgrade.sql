-- Health Boot migration
-- Date: 2026-03-17
-- Purpose: Phase 2 user workbench upgrades
--   1) appointment slot + appointment code
--   2) consult ticket / priority / last reply time
--   3) generic member feedback for order/report/consult satisfaction

SET @db_name = DATABASE();

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE `t_order` ADD COLUMN `appointmentSlot` varchar(64) NULL DEFAULT NULL COMMENT ''预约时段'' AFTER `patientIdCard`',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = @db_name
      AND table_name = 't_order'
      AND column_name = 'appointmentSlot'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE `t_order` ADD COLUMN `appointmentCode` varchar(32) NULL DEFAULT NULL COMMENT ''预约码/签到码'' AFTER `appointmentSlot`',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = @db_name
      AND table_name = 't_order'
      AND column_name = 'appointmentCode'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'CREATE INDEX `idx_order_date_slot` ON `t_order` (`orderDate`, `appointmentSlot`)',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = @db_name
      AND table_name = 't_order'
      AND index_name = 'idx_order_date_slot'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE `t_consult_session` ADD COLUMN `priority` varchar(16) NOT NULL DEFAULT ''NORMAL'' COMMENT ''工单优先级 NORMAL/URGENT'' AFTER `status`',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = @db_name
      AND table_name = 't_consult_session'
      AND column_name = 'priority'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE `t_consult_session` ADD COLUMN `ticket_no` varchar(32) NULL DEFAULT NULL COMMENT ''工单编号'' AFTER `priority`',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = @db_name
      AND table_name = 't_consult_session'
      AND column_name = 'ticket_no'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE `t_consult_session` ADD COLUMN `last_reply_time` datetime NULL DEFAULT NULL COMMENT ''健康管理师最近回复时间'' AFTER `last_msg_time`',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = @db_name
      AND table_name = 't_consult_session'
      AND column_name = 'last_reply_time'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) = 0,
        'CREATE UNIQUE INDEX `uk_consult_ticket_no` ON `t_consult_session` (`ticket_no`)',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = @db_name
      AND table_name = 't_consult_session'
      AND index_name = 'uk_consult_ticket_no'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS `t_member_feedback` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `member_id` int(11) NOT NULL COMMENT '会员ID',
  `biz_type` varchar(16) NOT NULL COMMENT 'ORDER/REPORT/CONSULT',
  `biz_id` int(11) NOT NULL COMMENT '业务ID',
  `score` int(11) NOT NULL COMMENT '评分 1-5',
  `comment` varchar(255) DEFAULT '' COMMENT '评价内容',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_feedback` (`member_id`,`biz_type`,`biz_id`),
  KEY `idx_feedback_biz` (`biz_type`,`biz_id`),
  KEY `idx_feedback_member` (`member_id`,`created_time`),
  CONSTRAINT `fk_member_feedback_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

UPDATE `t_order`
SET `appointmentSlot` = CASE
        WHEN `appointmentSlot` IS NOT NULL AND TRIM(`appointmentSlot`) != '' THEN `appointmentSlot`
        ELSE '上午 08:00-09:30'
    END,
    `appointmentCode` = CASE
        WHEN `appointmentCode` IS NOT NULL AND TRIM(`appointmentCode`) != '' THEN `appointmentCode`
        ELSE CONCAT('TJ', DATE_FORMAT(IFNULL(`orderDate`, NOW()), '%Y%m%d'), LPAD(`id`, 4, '0'))
    END
WHERE `appointmentSlot` IS NULL
   OR TRIM(`appointmentSlot`) = ''
   OR `appointmentCode` IS NULL
   OR TRIM(`appointmentCode`) = '';

UPDATE `t_consult_session`
SET `priority` = CASE
        WHEN `priority` IS NULL OR TRIM(`priority`) = '' THEN 'NORMAL'
        ELSE UPPER(TRIM(`priority`))
    END,
    `ticket_no` = CASE
        WHEN `ticket_no` IS NOT NULL AND TRIM(`ticket_no`) != '' THEN `ticket_no`
        ELSE CONCAT('CS', DATE_FORMAT(IFNULL(`created_time`, NOW()), '%Y%m%d'), LPAD(`id`, 4, '0'))
    END,
    `last_reply_time` = CASE
        WHEN `last_reply_time` IS NOT NULL THEN `last_reply_time`
        ELSE `last_msg_time`
    END;
