-- Health Boot test data cleanup and enrichment
-- Date: 2026-03-15
-- Scope: health_test only
-- Usage:
--   1) Import db/health_test.sql
--   2) Execute this file to clean legacy demo rows and add richer linkage samples

USE `health_test`;

-- ----------------------------
-- Clean legacy member demo data
-- ----------------------------
UPDATE `t_member` SET `email` = 'zhouhong83@demo.com', `heightCm` = 176, `weightKg` = 71, `bloodType` = 'B' WHERE `id` = 83;
UPDATE `t_member` SET `birthday` = '1944-07-01', `idCard` = '510101194407010017', `email` = 'sunzhiwei84@demo.com', `remark` = '高龄会员演示样本', `heightCm` = 168, `weightKg` = 63, `bloodType` = 'O' WHERE `id` = 84;
UPDATE `t_member` SET `fileNumber` = 'M2019004', `name` = '赵悦', `idCard` = '510101199910010024', `email` = 'zhaoyue85@demo.com', `birthday` = '1999-10-01', `remark` = '历史演示样本清洗', `healthmanager` = 'test', `heightCm` = 160, `weightKg` = 52, `bloodType` = 'A' WHERE `id` = 85;
UPDATE `t_member` SET `fileNumber` = 'M2019005', `name` = '王宁', `idCard` = '510101199909250018', `email` = 'wangning86@demo.com', `birthday` = '1999-09-25', `remark` = '历史演示样本清洗', `heightCm` = 175, `weightKg` = 68, `bloodType` = 'O' WHERE `id` = 86;
UPDATE `t_member` SET `fileNumber` = 'M2018007', `name` = '董宁', `idCard` = '510101197006240028', `email` = 'dongning89@demo.com', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 162, `weightKg` = 59, `bloodType` = 'B' WHERE `id` = 89;
UPDATE `t_member` SET `fileNumber` = 'M2020010', `name` = '陈柏', `idCard` = '510101197809020031', `email` = 'chenbai111@demo.com', `birthday` = '1978-09-02', `remark` = '历史演示样本清洗', `heightCm` = 169, `weightKg` = 66, `bloodType` = 'A' WHERE `id` = 111;
UPDATE `t_member` SET `name` = '孙文昊', `email` = 'sunwenhao113@demo.com', `birthday` = '1997-05-26', `remark` = '历史演示样本清洗', `heightCm` = 178, `weightKg` = 75, `bloodType` = 'AB' WHERE `id` = 113;
UPDATE `t_member` SET `name` = '唐睿泽', `idCard` = '510101199107200038', `email` = 'tangruize114@demo.com', `birthday` = '1991-07-20', `remark` = '历史演示样本清洗', `heightCm` = 181, `weightKg` = 79, `bloodType` = 'O' WHERE `id` = 114;
UPDATE `t_member` SET `fileNumber` = 'M2020013', `name` = '郝晴', `idCard` = '510101201607050044', `email` = 'haoqing116@demo.com', `remark` = '青少年样本', `heightCm` = 142, `weightKg` = 36, `bloodType` = 'A' WHERE `id` = 116;
UPDATE `t_member` SET `fileNumber` = 'M2020014', `name` = '苏文川', `idCard` = '510101200906300055', `email` = 'suwenchuan117@demo.com', `remark` = '青少年样本', `heightCm` = 150, `weightKg` = 43, `bloodType` = 'B' WHERE `id` = 117;
UPDATE `t_member` SET `fileNumber` = 'M2021015', `name` = '林青禾', `idCard` = '510101200906290066', `email` = 'linqinghe119@demo.com', `remark` = '青少年样本', `heightCm` = 148, `weightKg` = 42, `bloodType` = 'O' WHERE `id` = 119;
UPDATE `t_member` SET `fileNumber` = 'M2021016', `name` = '尤咏慈', `idCard` = '510101200105050077', `email` = 'youyongci120@demo.com', `birthday` = '2001-05-05', `remark` = '青年会员样本', `heightCm` = 171, `weightKg` = 63, `bloodType` = 'A' WHERE `id` = 120;
UPDATE `t_member` SET `fileNumber` = 'M2021017', `name` = '马豆豆', `idCard` = '510101201207020088', `email` = 'madoudou121@demo.com', `remark` = '儿童样本', `heightCm` = 136, `weightKg` = 34, `bloodType` = 'AB' WHERE `id` = 121;
UPDATE `t_member` SET `fileNumber` = 'M2021018', `name` = '王婷婷', `idCard` = '510101200107290099', `email` = 'wangtingting122@demo.com', `birthday` = '2001-07-29', `remark` = '青年会员样本', `heightCm` = 164, `weightKg` = 53, `bloodType` = 'B' WHERE `id` = 122;
UPDATE `t_member` SET `fileNumber` = 'M2021019', `name` = '郑雅', `idCard` = '510101199607110101', `email` = 'zhengya123@demo.com', `remark` = '历史演示样本清洗', `heightCm` = 167, `weightKg` = 57, `bloodType` = 'O' WHERE `id` = 123;
UPDATE `t_member` SET `fileNumber` = 'M2021027', `name` = '施珍祥', `idCard` = '510101200102090042', `email` = 'shizhenxiang127@demo.com', `remark` = '历史演示样本清洗', `heightCm` = 163, `weightKg` = 55, `bloodType` = 'AB' WHERE `id` = 127;
UPDATE `t_member` SET `fileNumber` = 'M2021029', `name` = '黄曦', `idCard` = '440105199811300413', `email` = 'huangxi129@demo.com', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 174, `weightKg` = 69, `bloodType` = 'A' WHERE `id` = 129;
UPDATE `t_member` SET `fileNumber` = 'M2021030', `name` = '黄熙然', `phoneNumber` = '15816860474', `email` = 'huangxiran130@demo.com', `birthday` = '2000-11-16', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 176, `weightKg` = 70, `bloodType` = 'O' WHERE `id` = 130;
UPDATE `t_member` SET `fileNumber` = 'M2021031', `name` = '周可欣', `sex` = '2', `idCard` = '510101199612150048', `phoneNumber` = '18880101311', `password` = 'e10adc3949ba59abbe56e057f20f883e', `email` = 'zhoukexin131@demo.com', `birthday` = '1996-12-15', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 165, `weightKg` = 54, `bloodType` = 'A' WHERE `id` = 131;
UPDATE `t_member` SET `fileNumber` = 'M2021032', `name` = '许安然', `sex` = '2', `idCard` = '510101199408220052', `phoneNumber` = '18880101312', `password` = 'e10adc3949ba59abbe56e057f20f883e', `email` = 'xuanran132@demo.com', `birthday` = '1994-08-22', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 166, `weightKg` = 52, `bloodType` = 'B' WHERE `id` = 132;
UPDATE `t_member` SET `fileNumber` = 'M2021033', `name` = '何嘉宁', `phoneNumber` = '18880101313', `password` = 'e10adc3949ba59abbe56e057f20f883e', `email` = 'hejianing133@demo.com', `birthday` = '1996-04-18', `idCard` = '510101199604180071', `remark` = '历史演示样本清洗', `heightCm` = 171, `weightKg` = 64, `bloodType` = 'O' WHERE `id` = 133;
UPDATE `t_member` SET `fileNumber` = 'M2021034', `name` = '梁思远', `sex` = '1', `idCard` = '510101199302270081', `phoneNumber` = '18880101314', `email` = 'liangsiyuan134@demo.com', `birthday` = '1993-02-27', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 178, `weightKg` = 72, `bloodType` = 'B' WHERE `id` = 134;
UPDATE `t_member` SET `fileNumber` = 'M20220135', `name` = '李晨曦', `sex` = '1', `idCard` = '510101199201170053', `phoneNumber` = '18880101315', `password` = 'e10adc3949ba59abbe56e057f20f883e', `email` = 'lichenxi135@demo.com', `birthday` = '1992-01-17', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 177, `weightKg` = 73, `bloodType` = 'A' WHERE `id` = 135;
UPDATE `t_member` SET `fileNumber` = 'M20220136', `name` = '张姗然', `idCard` = '510101199202110064', `phoneNumber` = '18880101316', `email` = 'zhangshanran136@demo.com', `birthday` = '1992-02-11', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 168, `weightKg` = 55, `bloodType` = 'AB' WHERE `id` = 136;
UPDATE `t_member` SET `fileNumber` = 'M20220137', `name` = '马鹏飞', `idCard` = '510101199004220065', `email` = 'mapengfei137@demo.com', `birthday` = '1990-04-22', `remark` = '历史演示样本清洗', `healthmanager` = 'admin', `heightCm` = 179, `weightKg` = 74, `bloodType` = 'O' WHERE `id` = 137;
UPDATE `t_member` SET `fileNumber` = 'M20220138', `name` = '王程', `email` = 'wangcheng138@demo.com', `remark` = '历史演示样本清洗', `heightCm` = 182, `weightKg` = 80, `bloodType` = 'B' WHERE `id` = 138;
UPDATE `t_member` SET `fileNumber` = 'M20220141', `name` = '陈星迪', `idCard` = '510101199805010075', `email` = 'chenxingdi141@demo.com', `birthday` = '1998-05-01', `remark` = '历史演示样本清洗', `heightCm` = 173, `weightKg` = 67, `bloodType` = 'A' WHERE `id` = 141;
UPDATE `t_member` SET `heightCm` = 172, `weightKg` = 69, `bloodType` = 'O' WHERE `id` = 142;
UPDATE `t_member` SET `heightCm` = 165, `weightKg` = 56, `bloodType` = 'A' WHERE `id` = 143;
UPDATE `t_member` SET `heightCm` = 178, `weightKg` = 74, `bloodType` = 'B' WHERE `id` = 144;
UPDATE `t_member` SET `heightCm` = 158, `weightKg` = 48, `bloodType` = 'O' WHERE `id` = 145;
UPDATE `t_member` SET `heightCm` = 170, `weightKg` = 72, `bloodType` = 'AB' WHERE `id` = 146;
UPDATE `t_member` SET `name` = '演示会员A', `email` = 'demo_member@health.test', `password` = 'e10adc3949ba59abbe56e057f20f883e' WHERE `id` = 82;

-- ----------------------------
-- Rebuild standardized backend test accounts
-- ----------------------------
UPDATE `t_user`
SET
  `birthday` = '1990-01-01',
  `gender` = 0,
  `password` = '$2a$10$pdgih0MTe6nVfBMSIk6Sxe7nK/g5vMaZuy7oInaQUGqJ6EABNx8Zi',
  `remark` = '医师测试账号',
  `station` = 1,
  `telephone` = '13900000001'
WHERE `username` = 'doctor_demo';

INSERT INTO `t_user` (`id`, `birthday`, `gender`, `username`, `password`, `remark`, `station`, `telephone`)
SELECT 18, '1990-01-01', 0, 'doctor_demo', '$2a$10$pdgih0MTe6nVfBMSIk6Sxe7nK/g5vMaZuy7oInaQUGqJ6EABNx8Zi', '医师测试账号', 1, '13900000001'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `t_user` WHERE `username` = 'doctor_demo'
);

DELETE FROM `t_user_role`
WHERE `user_id` = (SELECT `id` FROM `t_user` WHERE `username` = 'doctor_demo')
  AND `role_id` NOT IN (7, 17, 20);

INSERT IGNORE INTO `t_user_role` (`user_id`, `role_id`)
SELECT `id`, 7 FROM `t_user` WHERE `username` = 'doctor_demo';

INSERT IGNORE INTO `t_user_role` (`user_id`, `role_id`)
SELECT `id`, 17 FROM `t_user` WHERE `username` = 'doctor_demo';

INSERT IGNORE INTO `t_user_role` (`user_id`, `role_id`)
SELECT `id`, 20 FROM `t_user` WHERE `username` = 'doctor_demo';

DELETE FROM `t_user_institution`
WHERE `user_id` = (SELECT `id` FROM `t_user` WHERE `username` = 'doctor_demo')
  AND `address_id` <> 12;

INSERT IGNORE INTO `t_user_institution` (`user_id`, `address_id`)
SELECT `id`, 12 FROM `t_user` WHERE `username` = 'doctor_demo';

-- ----------------------------
-- Clean legacy order demo data
-- ----------------------------
UPDATE `t_order` SET `setmeal_id` = 25, `healthName` = 'admin', `suggestion` = '建议规律作息，减少高糖饮食，每周保持三次有氧运动。', `address_id` = 12, `patientName` = '何嘉宁', `patientIdCard` = '510101199604180071' WHERE `id` = 103;
UPDATE `t_order` SET `setmeal_id` = 12, `address_id` = 12, `patientName` = '李晨曦', `patientIdCard` = '510101199201170053' WHERE `id` = 104;
UPDATE `t_order` SET `address_id` = 13, `patientName` = '马鹏飞', `patientIdCard` = '510101199004220065' WHERE `id` = 105;
UPDATE `t_order` SET `healthName` = 'admin', `suggestion` = '建议控制精制糖摄入并保持每周至少三次有氧运动。', `address_id` = 12, `patientName` = '施珍祥', `patientIdCard` = '510101200102090042' WHERE `id` = 106;
UPDATE `t_order` SET `healthName` = 'admin', `suggestion` = '整体状态稳定，建议继续保持运动并定期复查。', `address_id` = 12, `patientName` = '王程', `patientIdCard` = '345678123412123412' WHERE `id` = 107;
UPDATE `t_order` SET `address_id` = 12, `patientName` = '施珍祥', `patientIdCard` = '510101200102090042' WHERE `id` = 108;

-- ----------------------------
-- Remove and rebuild enriched linkage samples
-- ----------------------------
DELETE FROM `t_health_report` WHERE `id` BETWEEN 6 AND 12;
DELETE FROM `t_order` WHERE `id` BETWEEN 116 AND 123;
DELETE FROM `t_member` WHERE `id` BETWEEN 147 AND 152;

INSERT INTO `t_member` (`id`, `fileNumber`, `name`, `sex`, `idCard`, `phoneNumber`, `regTime`, `password`, `email`, `birthday`, `heightCm`, `weightKg`, `bloodType`, `remark`, `healthmanager`) VALUES
(147, '24A006', '机构12样本F', '2', '510101199210180061', '13900000018', '2026-03-11', NULL, 'sample12f@demo.com', '1992-10-18', 161, 54, 'A', '机构联调增强样本', '孙志伟'),
(148, '24A007', '机构13样本G', '1', '510101198412250072', '13900000019', '2026-03-11', NULL, 'sample13g@demo.com', '1984-12-25', 176, 73, 'O', '机构联调增强样本', '李茂文'),
(149, '24A008', '机构15样本H', '2', '510101197904090083', '13900000020', '2026-03-12', NULL, 'sample15h@demo.com', '1979-04-09', 163, 58, 'B', '机构联调增强样本', '万家鑫'),
(150, '24A009', '机构12样本I', '1', '510101198907160094', '13900000021', '2026-03-12', NULL, 'sample12i@demo.com', '1989-07-16', 174, 77, 'AB', '机构联调增强样本', '周宏斌'),
(151, '24A010', '机构13样本J', '1', '510101196803020105', '13900000022', '2026-03-13', NULL, 'sample13j@demo.com', '1968-03-02', 170, 69, 'A', '机构联调增强样本', '孙志伟'),
(152, '24A011', '机构15样本K', '2', '510101200104270116', '13900000023', '2026-03-13', NULL, 'sample15k@demo.com', '2001-04-27', 166, 57, 'O', '机构联调增强样本', '万家鑫');

INSERT INTO `t_order` (`id`, `member_id`, `orderDate`, `orderType`, `orderStatus`, `setmeal_id`, `food`, `sport`, `healthName`, `suggestion`, `address_id`, `patientName`, `patientIdCard`, `cancelTime`, `cancelReason`, `rescheduleCount`, `rescheduleTime`, `rescheduleReason`) VALUES
(116, 142, '2026-02-12', '微信预约', '已到诊', 12, '低盐饮食,燕麦', '快走,拉伸', '孙志伟', '建议继续控制油盐并保持心肺训练。', 12, '机构12样本A', '510101199003120011', NULL, NULL, 0, NULL, NULL),
(117, 142, '2026-01-15', '电话预约', '已到诊', 12, '清淡饮食', '散步,拉伸', '孙志伟', '建议关注血压波动并坚持晨间运动。', 12, '机构12样本A', '510101199003120011', NULL, NULL, 0, NULL, NULL),
(118, 145, '2026-02-14', '微信预约', '已到诊', 25, '少糖饮食,鱼肉', '慢跑,核心训练', '周宏斌', '建议继续监测血糖并优化晚餐结构。', 12, '机构12样本D', '510101201405200044', NULL, NULL, 0, NULL, NULL),
(119, 147, '2026-03-11', '微信预约', '已到诊', 25, '鸡胸肉,糙米', '椭圆机,力量训练', '孙志伟', '整体状态平稳，建议保持体重管理。', 12, '机构12样本F', '510101199210180061', NULL, NULL, 0, NULL, NULL),
(120, 148, '2026-03-12', '电话预约', '未到诊', 12, NULL, NULL, NULL, NULL, 13, '机构13样本G', '510101198412250072', NULL, NULL, 0, NULL, NULL),
(121, 149, '2026-03-12', '微信预约', '已取消', 25, NULL, NULL, NULL, NULL, 15, '机构15样本H', '510101197904090083', '2026-03-11 19:20:00', '临时出差', 0, NULL, NULL),
(122, 150, '2026-03-13', '微信预约', '已到诊', 25, '控油饮食,高纤维主食', '快走,骑行', '周宏斌', '建议一个月后复查血脂并保持规律作息。', 12, '机构12样本I', '510101198907160094', NULL, NULL, 1, '2026-03-12 10:30:00', '客户主动改期'),
(123, 151, '2026-03-13', '电话预约', '未到诊', 12, NULL, NULL, NULL, NULL, 13, '机构13样本J', '510101196803020105', NULL, NULL, 0, NULL, NULL);

INSERT INTO `t_health_report` (`id`, `order_id`, `member_id`, `report_no`, `report_date`, `report_status`, `risk_level`, `abnormal_count`, `indicator_count`, `overall_summary`, `abnormal_summary`, `key_indicators`, `institution_name`, `published_time`, `published_by`, `query_count`, `version_no`, `created_time`, `updated_time`) VALUES
(6, 116, 142, 'RPT202602120006', '2026-02-12', 'PUBLISHED', '中风险', 1, 4, '血压较上次有所改善，建议继续保持饮食控制和运动计划。', '收缩压轻度偏高', '血压、BMI、空腹血糖、总胆固醇', '成都街道卫生处', '2026-02-12 15:00:00', '孙志伟', 2, 1, '2026-02-12 14:20:00', '2026-02-12 15:00:00'),
(7, 117, 142, 'RPT202601150007', '2026-01-15', 'PUBLISHED', '高风险', 2, 4, '存在血压与体重双重管理压力，建议连续跟踪三个月。', '血压偏高、BMI偏高', '血压、BMI、空腹血糖、总胆固醇', '成都街道卫生处', '2026-01-15 16:10:00', '孙志伟', 1, 1, '2026-01-15 15:35:00', '2026-01-15 16:10:00'),
(8, 118, 145, 'RPT202602140008', '2026-02-14', 'PUBLISHED', '中风险', 1, 4, '血糖控制较前期稳定，建议继续维持晚餐清淡和规律运动。', '空腹血糖偏高', '空腹血糖、糖化血红蛋白、BMI、血压', '成都街道卫生处', '2026-02-14 17:20:00', '周宏斌', 1, 1, '2026-02-14 16:45:00', '2026-02-14 17:20:00'),
(9, 119, 147, 'RPT202603110009', '2026-03-11', 'PUBLISHED', '低风险', 0, 4, '本次体检整体稳定，建议保持当前作息和饮食习惯。', '未见明显异常', '血压、血糖、血脂、BMI', '成都街道卫生处', '2026-03-11 11:30:00', '孙志伟', 0, 1, '2026-03-11 11:00:00', '2026-03-11 11:30:00'),
(10, 122, 150, 'RPT202603130010', '2026-03-13', 'PUBLISHED', '中风险', 1, 4, '血脂存在轻度异常，建议一个月后复查并减少高油饮食。', '总胆固醇偏高', '总胆固醇、甘油三酯、BMI、血压', '成都街道卫生处', '2026-03-13 17:00:00', '周宏斌', 0, 1, '2026-03-13 16:20:00', '2026-03-13 17:00:00'),
(11, 110, 143, 'RPT202603100011', '2026-03-10', 'PUBLISHED', '低风险', 0, 3, '本次体检整体平稳，建议保持规律作息并按时复查。', '未见明显异常', '血糖、血脂、BMI', '成都东方医院', '2026-03-10 18:00:00', '李茂文', 3, 2, '2026-03-10 11:00:00', '2026-03-10 18:00:00');

UPDATE `t_health_report` SET `query_count` = 4 WHERE `id` IN (1, 2, 4, 5);

-- ----------------------------
-- Fix institution demo assets
-- ----------------------------
UPDATE `t_address` SET `img` = '076fe26f-0670-47bd-a4ba-ea15e92bd87f5.jpg' WHERE `id` = 12;
UPDATE `t_address` SET `img` = '6c459225-791b-4b42-9057-b101ef6555d19.jpg' WHERE `id` = 13;
UPDATE `t_address` SET `img` = 'd7794947-4209-4be0-be4a-4962f04f23b49.jpg' WHERE `id` = 15;

-- ----------------------------
-- Ensure follow-up tables exist for manager reports/workbench
-- ----------------------------
CREATE TABLE IF NOT EXISTS `t_followup_task` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `member_id` int(11) NOT NULL COMMENT '会员ID',
  `report_id` int(11) NULL DEFAULT NULL COMMENT '关联报告ID（可空）',
  `manager_name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT '管理员' COMMENT '健康管理师/管理员',
  `risk_level` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '风险等级快照',
  `due_date` date NULL DEFAULT NULL COMMENT '随访到期日',
  `status` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE/CLOSED',
  `goal` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '随访目标',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `done_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `done_note` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '完成备注',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_followup_manager_status_due`(`manager_name`, `status`, `due_date`) USING BTREE,
  INDEX `idx_followup_member_time`(`member_id`, `created_time`) USING BTREE,
  CONSTRAINT `fk_followup_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_followup_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

CREATE TABLE IF NOT EXISTS `t_followup_record` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `task_id` int(11) NOT NULL COMMENT '任务ID',
  `member_id` int(11) NOT NULL COMMENT '会员ID',
  `manager_name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT '管理员' COMMENT '随访人',
  `record_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '随访时间',
  `result_score` int(11) NULL DEFAULT NULL COMMENT '结果评分(0-100)',
  `result_level` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '结果等级',
  `note` varchar(500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT '随访记录',
  `ai_script` varchar(2000) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '' COMMENT 'AI话术（可选）',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_record_task_time`(`task_id`, `record_time`) USING BTREE,
  CONSTRAINT `fk_record_task` FOREIGN KEY (`task_id`) REFERENCES `t_followup_task` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_record_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

-- ----------------------------
-- Rebuild follow-up/intervention samples
-- ----------------------------
DELETE FROM `t_followup_record` WHERE `id` BETWEEN 9001 AND 9010;
DELETE FROM `t_followup_task` WHERE `id` BETWEEN 9001 AND 9006;
DELETE FROM `t_intervention_feedback` WHERE `record_id` BETWEEN 9101 AND 9110 OR `member_id` IN (142, 143, 145, 147, 150);
DELETE FROM `t_intervention_plan_record` WHERE `id` BETWEEN 9101 AND 9110 OR `member_id` IN (142, 143, 145, 147, 150);
DELETE FROM `t_intervention_plan` WHERE `member_id` IN (142, 143, 145, 147, 150);

INSERT INTO `t_intervention_plan`
(`member_id`, `food_plan`, `sport_plan`, `comment`, `updated_by`, `updated_time`, `status`, `goal_achieved`, `achieved_note`, `close_reason`, `close_by`, `close_time`) VALUES
(142, '少盐饮食、增加粗粮和深色蔬菜', '每周快走4次，每次40分钟', '围绕血压和体重进行三个月管理', '孙志伟', '2026-03-12 10:00:00', 'ACTIVE', 0, '', '', '', NULL),
(143, '控制晚餐总热量，早餐补充优质蛋白', '每周游泳2次，日均步数9000+', '维持低风险状态，持续观察睡眠质量', '李茂文', '2026-03-10 09:30:00', 'ACTIVE', 0, '', '', '', NULL),
(145, '控制精制糖摄入，保持高纤维主食', '每周慢跑3次，配合核心训练', '针对血糖轻度异常进行阶段干预', '周宏斌', '2026-03-13 11:20:00', 'ACTIVE', 0, '', '', '', NULL),
(147, '保持清淡饮食，减少夜宵', '每周力量训练2次，骑行2次', '新会员建立基础生活方式管理计划', '孙志伟', '2026-03-11 16:00:00', 'ACTIVE', 0, '', '', '', NULL),
(150, '减少高油食物，增加膳食纤维', '快走与骑行交替，每周至少4次', '围绕血脂指标安排复查前管理', '周宏斌', '2026-03-13 16:30:00', 'ACTIVE', 0, '', '', '', NULL);

INSERT INTO `t_intervention_plan_record`
(`id`, `member_id`, `version_no`, `food_plan`, `sport_plan`, `comment`, `updated_by`, `updated_time`, `change_reason`, `status`, `goal_achieved`, `achieved_note`, `close_reason`, `close_by`, `close_time`) VALUES
(9101, 142, 1, '减少油盐摄入，早餐加入燕麦', '快走每周3次，每次30分钟', '初始评估后建立基础方案', '孙志伟', '2026-02-12 15:30:00', '初始建档', 'ACTIVE', 0, '', '', '', NULL),
(9102, 142, 2, '少盐饮食、增加粗粮和深色蔬菜', '每周快走4次，每次40分钟', '结合二次报告调整饮食和运动频次', '孙志伟', '2026-03-12 10:00:00', '报告复评调整', 'ACTIVE', 0, '', '', '', NULL),
(9103, 143, 1, '控制晚餐总热量，早餐补充优质蛋白', '每周游泳2次，日均步数9000+', '低风险会员维持性方案', '李茂文', '2026-03-10 09:30:00', '初始建档', 'ACTIVE', 0, '', '', '', NULL),
(9104, 145, 1, '降低精制糖和含糖饮料摄入', '每周慢跑2次，每次25分钟', '围绕空腹血糖异常建立初版方案', '周宏斌', '2026-02-14 17:40:00', '初始建档', 'ACTIVE', 0, '', '', '', NULL),
(9105, 145, 2, '控制精制糖摄入，保持高纤维主食', '每周慢跑3次，配合核心训练', '根据复盘结果上调运动频次', '周宏斌', '2026-03-13 11:20:00', '阶段复盘调整', 'ACTIVE', 0, '', '', '', NULL),
(9106, 147, 1, '保持清淡饮食，减少夜宵', '每周力量训练2次，骑行2次', '新会员基础生活方式干预', '孙志伟', '2026-03-11 16:00:00', '初始建档', 'ACTIVE', 0, '', '', '', NULL),
(9107, 150, 1, '减少高油食物，增加膳食纤维', '快走与骑行交替，每周至少4次', '围绕血脂异常建立一月复查计划', '周宏斌', '2026-03-13 16:30:00', '初始建档', 'ACTIVE', 0, '', '', '', NULL);

INSERT INTO `t_intervention_feedback`
(`id`, `record_id`, `member_id`, `confirm_status`, `feedback_text`, `feedback_time`) VALUES
(9201, 9102, 142, '已确认', '饮食调整已执行一周，血压记录较稳定。', '2026-03-13 08:30:00'),
(9202, 9105, 145, '已确认', '跑步计划可以坚持，晚餐控糖执行中。', '2026-03-14 19:10:00'),
(9203, 9106, 147, '已确认', '整体适应良好，已开始记录睡眠和体重。', '2026-03-12 20:00:00');

INSERT INTO `t_followup_task`
(`id`, `member_id`, `report_id`, `manager_name`, `risk_level`, `due_date`, `status`, `goal`, `created_time`, `updated_time`, `done_time`, `done_note`) VALUES
(9001, 142, 6, '孙志伟', '中风险', '2026-03-18', 'DONE', '确认血压管理执行情况', '2026-03-12 15:10:00', '2026-03-14 09:20:00', '2026-03-14 09:20:00', '已完成电话随访，血压记录稳定。'),
(9002, 145, 8, '周宏斌', '中风险', '2026-03-20', 'PENDING', '跟进控糖和运动执行情况', '2026-03-14 08:50:00', '2026-03-14 08:50:00', NULL, ''),
(9003, 147, 9, '孙志伟', '低风险', '2026-03-22', 'PENDING', '新会员一周适应情况回访', '2026-03-11 11:40:00', '2026-03-11 11:40:00', NULL, ''),
(9004, 150, 10, '周宏斌', '中风险', '2026-03-28', 'DONE', '确认饮食调整和复查计划', '2026-03-13 17:10:00', '2026-03-15 10:00:00', '2026-03-15 10:00:00', '已确认下次复查时间，饮食方案已执行。'),
(9005, 143, 11, '李茂文', '低风险', '2026-03-25', 'DONE', '例行回访睡眠和运动情况', '2026-03-10 18:20:00', '2026-03-12 14:30:00', '2026-03-12 14:30:00', '状态稳定，建议维持。'),
(9006, 151, NULL, '孙志伟', '一般', '2026-03-30', 'PENDING', '跟进入组后首月生活方式执行情况', '2026-03-13 12:00:00', '2026-03-13 12:00:00', NULL, '');

INSERT INTO `t_followup_record`
(`id`, `task_id`, `member_id`, `manager_name`, `record_time`, `result_score`, `result_level`, `note`, `ai_script`, `created_time`) VALUES
(9001, 9001, 142, '孙志伟', '2026-03-14 09:20:00', 85, '稳定', '会员能坚持记录晨间血压，饮食执行较好。', '先确认最近一周血压记录，再追问运动频次和盐分控制情况。', '2026-03-14 09:20:00'),
(9002, 9004, 150, '周宏斌', '2026-03-15 10:00:00', 82, '改善', '已按建议减少高油饮食，确认一个月后复查。', '围绕血脂管理复盘一周饮食，再确认复查时间和执行难点。', '2026-03-15 10:00:00'),
(9003, 9005, 143, '李茂文', '2026-03-12 14:30:00', 90, '稳定', '运动与睡眠情况稳定，无明显不适。', '确认睡眠、步数和最近是否有异常不适。', '2026-03-12 14:30:00');
