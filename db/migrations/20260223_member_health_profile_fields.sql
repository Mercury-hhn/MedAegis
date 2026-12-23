-- Health Boot migration
-- Feature: Member health profile fields (height/weight/blood type)
-- Date: 2026-02-23

ALTER TABLE `t_member`
    ADD COLUMN `heightCm` int(11) NULL DEFAULT NULL COMMENT '身高(cm)' AFTER `birthday`,
    ADD COLUMN `weightKg` float NULL DEFAULT NULL COMMENT '体重(kg)' AFTER `heightCm`,
    ADD COLUMN `bloodType` varchar(8) NULL DEFAULT '' COMMENT '血型' AFTER `weightKg`;

