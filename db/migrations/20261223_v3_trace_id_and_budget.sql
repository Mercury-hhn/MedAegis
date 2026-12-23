-- Health Boot V3.0 Migration (Phase V3-1)
-- Date: 2026-12-23
-- Purpose: Add trace_id column and index on t_ai_call_log for full-chain HTTP -> Dubbo -> Provider -> LLM traceability

SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS `sp_health_v3_add_col_if_missing`;
DROP PROCEDURE IF EXISTS `sp_health_v3_add_idx_if_missing`;

DELIMITER $$
CREATE PROCEDURE `sp_health_v3_add_col_if_missing`(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_ddl VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN ', p_ddl);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$

CREATE PROCEDURE `sp_health_v3_add_idx_if_missing`(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_ddl VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND INDEX_NAME = p_index
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_ddl);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL `sp_health_v3_add_col_if_missing`(
    't_ai_call_log',
    'trace_id',
    '`trace_id` varchar(64) NULL COMMENT ''全链路追踪 TraceId（HTTP -> Dubbo -> Provider -> LLM）'' AFTER `id`'
);

CALL `sp_health_v3_add_idx_if_missing`(
    't_ai_call_log',
    'idx_ai_call_log_trace_id',
    'INDEX `idx_ai_call_log_trace_id` (`trace_id`) USING BTREE'
);

DROP PROCEDURE IF EXISTS `sp_health_v3_add_col_if_missing`;
DROP PROCEDURE IF EXISTS `sp_health_v3_add_idx_if_missing`;
