-- Health Boot migration
-- Feature: CheckItem structured fields (unit / ref range / value type) for report display
-- Date: 2026-02-23

ALTER TABLE `t_checkitem`
    ADD COLUMN `unit` varchar(16) NULL DEFAULT NULL COMMENT '单位' AFTER `remark`,
    ADD COLUMN `refMin` float NULL DEFAULT NULL COMMENT '参考范围最小值' AFTER `unit`,
    ADD COLUMN `refMax` float NULL DEFAULT NULL COMMENT '参考范围最大值' AFTER `refMin`,
    ADD COLUMN `valueType` varchar(16) NULL DEFAULT 'NUM' COMMENT '值类型 NUM/TEXT' AFTER `refMax`;

