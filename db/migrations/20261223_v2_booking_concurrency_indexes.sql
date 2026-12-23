-- Health Boot V2.0 Migration
-- Date: 2026-12-23
-- Purpose: Add unique date index on t_ordersetting and composite dedup index on t_order for high-concurrency booking

SET NAMES utf8mb4;

-- 1. Safely deduplicate any accidental duplicate orderDate rows in t_ordersetting before creating unique index
DELETE t1
FROM `t_ordersetting` t1
INNER JOIN `t_ordersetting` t2
  ON t1.`orderDate` = t2.`orderDate`
 AND t1.`id` < t2.`id`;

DROP PROCEDURE IF EXISTS `sp_health_v2_booking_add_index`;
DELIMITER $$
CREATE PROCEDURE `sp_health_v2_booking_add_index`(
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

CALL `sp_health_v2_booking_add_index`(
    't_ordersetting',
    'uk_ordersetting_date',
    'UNIQUE INDEX `uk_ordersetting_date` (`orderDate`) USING BTREE'
);

CALL `sp_health_v2_booking_add_index`(
    't_order',
    'idx_order_member_date_setmeal_status',
    'INDEX `idx_order_member_date_setmeal_status` (`member_id`, `orderDate`, `setmeal_id`, `orderStatus`) USING BTREE'
);

DROP PROCEDURE IF EXISTS `sp_health_v2_booking_add_index`;
