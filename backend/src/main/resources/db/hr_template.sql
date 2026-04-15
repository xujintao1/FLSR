-- 模板管理表
CREATE TABLE IF NOT EXISTS `hr_template` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `step_code` varchar(50) NOT NULL COMMENT '步骤代码',
  `step_name` varchar(100) DEFAULT NULL COMMENT '步骤名称',
  `template_name` varchar(255) DEFAULT NULL COMMENT '模板文件名',
  `template_path` varchar(500) DEFAULT NULL COMMENT '模板存储路径',
  `file_type` varchar(20) DEFAULT NULL COMMENT '文件类型: docx, xlsx',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_step_code` (`step_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招聘模板管理表';
