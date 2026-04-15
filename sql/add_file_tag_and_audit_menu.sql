-- 文件标签表
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `file_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL COMMENT '标签名称',
  `color` varchar(20) DEFAULT '#409eff' COMMENT '标签颜色',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `use_count` int DEFAULT 0 COMMENT '使用次数',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件标签表';

-- 审计日志菜单（放在系统管理模块下）
INSERT INTO sys_menu (menu_name, parent_id, path, component, icon, sort, menu_type, visible, perms)
SELECT '审计日志', 6, '/system/audit', 'system/AuditLog', 'Document', 7, 'C', 1, 'system:audit:list'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = '/system/audit');
