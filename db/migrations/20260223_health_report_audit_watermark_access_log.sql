-- Health Boot migration
-- Feature: Health report audit/signature + access/download log (for watermark & traceability)
-- Date: 2026-02-23

CREATE TABLE IF NOT EXISTS `t_health_report_audit` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `report_id` int(11) NOT NULL COMMENT '报告ID',
  `audit_status` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'PENDING/APPROVED/REJECTED',
  `auditor` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT 'system' COMMENT '审核人',
  `signature` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '签名/盖章人',
  `remark` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '审核备注',
  `audit_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_audit_report_time`(`report_id`, `audit_time`) USING BTREE,
  INDEX `idx_audit_status`(`audit_status`) USING BTREE,
  CONSTRAINT `fk_audit_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

CREATE TABLE IF NOT EXISTS `t_health_report_access_log` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `report_id` int(11) NOT NULL COMMENT '报告ID',
  `member_id` int(11) NULL DEFAULT NULL COMMENT '会员ID（用户侧访问时）',
  `operator` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '操作者（用户名/手机号等）',
  `role` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT 'MEMBER/MANAGER/ADMIN',
  `action` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'VIEW_DETAIL/PDF_INLINE/PDF_DOWNLOAD/EXPORT',
  `channel` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT 'MOBILE/BACKEND',
  `remark` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '备注',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_access_report_time`(`report_id`, `created_time`) USING BTREE,
  INDEX `idx_access_member_time`(`member_id`, `created_time`) USING BTREE,
  INDEX `idx_access_action`(`action`) USING BTREE,
  CONSTRAINT `fk_access_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_access_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

