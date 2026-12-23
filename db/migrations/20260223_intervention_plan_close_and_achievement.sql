-- Health Boot migration
-- Date: 2026-02-23
-- Purpose: Intervention plan close + achievement (A4/B3)

ALTER TABLE `t_intervention_plan`
    ADD COLUMN `status` varchar(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/CLOSED' AFTER `updated_time`,
    ADD COLUMN `goal_achieved` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否达标 0否 1是' AFTER `status`,
    ADD COLUMN `achieved_note` varchar(255) NULL DEFAULT '' COMMENT '达标说明' AFTER `goal_achieved`,
    ADD COLUMN `close_reason` varchar(255) NULL DEFAULT '' COMMENT '关闭原因' AFTER `achieved_note`,
    ADD COLUMN `close_by` varchar(64) NULL DEFAULT '' COMMENT '关闭人' AFTER `close_reason`,
    ADD COLUMN `close_time` datetime NULL DEFAULT NULL COMMENT '关闭时间' AFTER `close_by`;

CREATE INDEX `idx_plan_status_time` ON `t_intervention_plan` (`status`, `updated_time`);

ALTER TABLE `t_intervention_plan_record`
    ADD COLUMN `status` varchar(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/CLOSED' AFTER `change_reason`,
    ADD COLUMN `goal_achieved` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否达标 0否 1是' AFTER `status`,
    ADD COLUMN `achieved_note` varchar(255) NULL DEFAULT '' COMMENT '达标说明' AFTER `goal_achieved`,
    ADD COLUMN `close_reason` varchar(255) NULL DEFAULT '' COMMENT '关闭原因' AFTER `achieved_note`,
    ADD COLUMN `close_by` varchar(64) NULL DEFAULT '' COMMENT '关闭人' AFTER `close_reason`,
    ADD COLUMN `close_time` datetime NULL DEFAULT NULL COMMENT '关闭时间' AFTER `close_by`;

CREATE INDEX `idx_plan_record_status_time` ON `t_intervention_plan_record` (`status`, `updated_time`);

