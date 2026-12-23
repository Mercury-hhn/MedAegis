-- Health Boot migration
-- Date: 2026-02-23
-- Purpose: Add suggestion audit flow fields for orders (A5)

ALTER TABLE `t_order`
    ADD COLUMN `suggestionStatus` varchar(16) NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED' AFTER `cancelReason`,
    ADD COLUMN `suggestionAuditBy` varchar(64) NULL DEFAULT NULL COMMENT '审核人' AFTER `suggestionStatus`,
    ADD COLUMN `suggestionAuditTime` datetime NULL DEFAULT NULL COMMENT '审核时间' AFTER `suggestionAuditBy`,
    ADD COLUMN `suggestionAuditRemark` varchar(255) NULL DEFAULT NULL COMMENT '审核备注/驳回原因' AFTER `suggestionAuditTime`;

CREATE INDEX `idx_order_suggestion_status` ON `t_order` (`suggestionStatus`, `orderDate`);

