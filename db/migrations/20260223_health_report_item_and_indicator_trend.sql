-- Health Boot migration
-- Feature: Health report indicator items + indicator-level trend
-- Date: 2026-02-23

CREATE TABLE IF NOT EXISTS `t_health_report_item` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `report_id` int(11) NOT NULL COMMENT '报告ID',
  `member_id` int(11) NOT NULL COMMENT '会员ID',
  `indicator_code` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '指标编码',
  `indicator_name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '指标名称',
  `value_num` decimal(10,2) NULL DEFAULT NULL COMMENT '数值型结果',
  `value_text` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '文本型结果',
  `unit` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '单位',
  `ref_min` decimal(10,2) NULL DEFAULT NULL COMMENT '参考下限',
  `ref_max` decimal(10,2) NULL DEFAULT NULL COMMENT '参考上限',
  `is_abnormal` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否异常 0/1',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_report_item_report`(`report_id`) USING BTREE,
  INDEX `idx_report_item_member_code`(`member_id`, `indicator_code`, `created_time`) USING BTREE,
  CONSTRAINT `fk_report_item_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_report_item_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

