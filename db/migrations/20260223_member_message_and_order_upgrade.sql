-- Health Boot migration
-- Date: 2026-02-23
-- Purpose: Message center (t_member_message) + order cancel + family report linkage fields

-- 1) Order: add patient/cancel fields
ALTER TABLE `t_order`
    ADD COLUMN `patientName` varchar(64) NULL DEFAULT NULL COMMENT '体检人姓名' AFTER `address_id`,
    ADD COLUMN `patientIdCard` varchar(18) NULL DEFAULT NULL COMMENT '体检人身份证号' AFTER `patientName`,
    ADD COLUMN `cancelTime` datetime NULL DEFAULT NULL COMMENT '取消时间' AFTER `patientIdCard`,
    ADD COLUMN `cancelReason` varchar(255) NULL DEFAULT NULL COMMENT '取消原因' AFTER `cancelTime`;

CREATE INDEX `idx_member_patient` ON `t_order` (`member_id`, `patientIdCard`);

-- 2) Family: add idCard/sex/birthday
ALTER TABLE `t_member_family`
    ADD COLUMN `id_card` varchar(18) NULL DEFAULT NULL COMMENT '身份证号' AFTER `relationship`,
    ADD COLUMN `sex` varchar(8) NULL DEFAULT '' COMMENT '性别' AFTER `id_card`,
    ADD COLUMN `birthday` date NULL DEFAULT NULL COMMENT '生日' AFTER `sex`;

CREATE UNIQUE INDEX `uk_member_id_card` ON `t_member_family` (`member_id`, `id_card`);

-- 3) Member messages
DROP TABLE IF EXISTS `t_member_message`;
CREATE TABLE `t_member_message`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `member_id` int(11) NOT NULL COMMENT '会员ID',
  `category` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM/ORDER/REPORT/CONSULT',
  `title` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '标题',
  `content` varchar(500) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '内容',
  `link_type` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT 'ORDER_DETAIL/REPORT_DETAIL/CONSULT_CENTER/URL',
  `link_id` int(11) NULL DEFAULT NULL COMMENT '关联ID',
  `link_url` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '跳转URL',
  `is_read` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否已读 0否 1是',
  `read_time` datetime NULL DEFAULT NULL COMMENT '阅读时间',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_msg_member_time`(`member_id`, `created_time`) USING BTREE,
  INDEX `idx_msg_member_read`(`member_id`, `is_read`) USING BTREE,
  INDEX `idx_msg_member_category`(`member_id`, `category`) USING BTREE,
  CONSTRAINT `fk_message_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci ROW_FORMAT = Compact;

