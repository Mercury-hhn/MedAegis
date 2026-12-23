-- Health Boot V3.0 Migration (Phase V3-5)
-- Date: 2026-12-23
-- Purpose: Widen PII columns for AES-256-GCM ciphertexts and add HMAC-SHA256 blind index columns/indexes on t_member

SET NAMES utf8mb4;

ALTER TABLE `t_member`
    MODIFY COLUMN `phoneNumber` varchar(128) NULL COMMENT '手机号（支持 AES-256-GCM 密文与历史明文平滑兼容）',
    MODIFY COLUMN `idCard` varchar(128) NULL COMMENT '身份证号（支持 AES-256-GCM 密文与历史明文平滑兼容）';

DROP PROCEDURE IF EXISTS `sp_health_v3_pii_upgrade`;
DELIMITER $$
CREATE PROCEDURE `sp_health_v3_pii_upgrade`()
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_order' AND COLUMN_NAME = 'patientIdCard'
    ) THEN
        ALTER TABLE `t_order` MODIFY COLUMN `patientIdCard` varchar(128) NULL COMMENT '体检人身份证号';
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_member' AND COLUMN_NAME = 'phone_hash'
    ) THEN
        ALTER TABLE `t_member` ADD COLUMN `phone_hash` varchar(64) NULL COMMENT '手机号 HMAC-SHA256 盲索引（支持密文库精确查寻）' AFTER `phoneNumber`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_member' AND COLUMN_NAME = 'idcard_hash'
    ) THEN
        ALTER TABLE `t_member` ADD COLUMN `idcard_hash` varchar(64) NULL COMMENT '身份证号 HMAC-SHA256 盲索引' AFTER `idCard`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_member' AND INDEX_NAME = 'idx_member_phone_hash'
    ) THEN
        ALTER TABLE `t_member` ADD INDEX `idx_member_phone_hash` (`phone_hash`) USING BTREE;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_member' AND INDEX_NAME = 'idx_member_idcard_hash'
    ) THEN
        ALTER TABLE `t_member` ADD INDEX `idx_member_idcard_hash` (`idcard_hash`) USING BTREE;
    END IF;
END$$
DELIMITER ;

CALL `sp_health_v3_pii_upgrade`();
DROP PROCEDURE IF EXISTS `sp_health_v3_pii_upgrade`;
