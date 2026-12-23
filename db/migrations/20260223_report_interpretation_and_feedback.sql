-- Health Boot migration
-- Date: 2026-02-23
-- Purpose: Report interpretation + member feedback (B5)

CREATE TABLE IF NOT EXISTS `t_report_interpretation` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `report_id` int(11) NOT NULL COMMENT '报告ID',
  `member_id` int(11) NOT NULL COMMENT '会员ID',
  `manager_name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT '' COMMENT '解读人',
  `content` varchar(2000) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT '' COMMENT '解读内容',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_interpretation_report`(`report_id`) USING BTREE,
  INDEX `idx_interpretation_member_time`(`member_id`, `updated_time`) USING BTREE,
  CONSTRAINT `fk_interpretation_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_interpretation_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

CREATE TABLE IF NOT EXISTS `t_report_interpretation_reply` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `interpretation_id` int(11) NOT NULL COMMENT '解读ID',
  `sender_role` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'MEMBER/MANAGER',
  `sender_name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '发送人名称',
  `content` varchar(500) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '内容',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_reply_interpretation_time`(`interpretation_id`, `created_time`) USING BTREE,
  CONSTRAINT `fk_reply_interpretation` FOREIGN KEY (`interpretation_id`) REFERENCES `t_report_interpretation` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

