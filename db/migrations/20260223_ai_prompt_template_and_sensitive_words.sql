-- Health Boot migration
-- Date: 2026-02-23
-- Purpose: D1 AI治理：提示词模板 + 敏感词（基础版）

CREATE TABLE IF NOT EXISTS `t_prompt_template` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `code` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '模板编码（唯一）',
  `name` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '模板名称',
  `scene` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'AI' COMMENT '场景',
  `system_tpl` varchar(2000) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'system 提示词模板',
  `user_tpl` varchar(2000) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'user 提示词模板',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用 0否 1是',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_prompt_code`(`code`) USING BTREE,
  INDEX `idx_prompt_scene`(`scene`) USING BTREE,
  INDEX `idx_prompt_enabled`(`enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

CREATE TABLE IF NOT EXISTS `t_sensitive_word` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `word` varchar(64) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '敏感词',
  `level` varchar(16) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL DEFAULT 'BLOCK' COMMENT 'BLOCK/MASK',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用 0否 1是',
  `created_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_sensitive_word`(`word`) USING BTREE,
  INDEX `idx_sensitive_enabled`(`enabled`) USING BTREE,
  INDEX `idx_sensitive_level`(`level`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=Compact;

