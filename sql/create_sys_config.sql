-- 系统配置表
CREATE TABLE IF NOT EXISTS `sys_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_group` varchar(50) NOT NULL COMMENT '配置分组',
  `config_key` varchar(100) NOT NULL COMMENT '配置键',
  `config_value` text COMMENT '配置值',
  `value_type` varchar(20) DEFAULT 'string' COMMENT '值类型: string, boolean, number',
  `description` varchar(200) DEFAULT NULL COMMENT '描述',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 初始化OA配置
INSERT INTO `sys_config` (`config_group`, `config_key`, `config_value`, `value_type`, `description`) VALUES
('oa_integration', 'oa_api_url', 'https://oa.ahzhongheng.com/api', 'string', 'OA系统API地址'),
('oa_integration', 'oa_api_key', '', 'string', 'OA API Key'),
('oa_integration', 'oa_api_secret', '', 'string', 'OA API Secret'),
('oa_integration', 'oa_callback_url', 'https://rlxz.ahzhongheng.com/api/oa/callback/status', 'string', 'OA审批回调地址'),
('oa_integration', 'oa_auth_enabled', 'true', 'boolean', '是否启用API认证'),
('workflow', 'regular_workflow_type', 'HR_REGULAR', 'string', '转正审批流程标识'),
('workflow', 'transfer_workflow_type', 'HR_TRANSFER', 'string', '调转审批流程标识'),
('workflow', 'leave_workflow_type', 'HR_LEAVE', 'string', '离职审批流程标识'),
('workflow', 'renewal_workflow_type', 'HR_RENEWAL', 'string', '续签审批流程标识'),
('workflow', 'workflow_enabled', 'true', 'boolean', '是否启用OA审批流程')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);

-- 添加OA流程配置菜单（系统管理的id默认为6）
INSERT INTO `sys_menu` (`parent_id`, `menu_name`, `menu_type`, `path`, `component`, `perms`, `icon`, `sort`, `visible`) VALUES
(6, 'OA流程配置', 'C', '/system/config', 'system/Config', 'system:config:view', 'Setting', 60, 1)
ON DUPLICATE KEY UPDATE parent_id = 6, path = VALUES(path);
