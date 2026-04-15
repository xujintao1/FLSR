-- 履职考核配置表（任务人-评价人对应关系）
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `hr_performance_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '任务人（员工ID）',
  `evaluator_id` bigint NOT NULL COMMENT '评价人（员工ID）',
  `enabled` tinyint DEFAULT 1 COMMENT '是否启用 1启用 0禁用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_evaluator` (`emp_id`),
  KEY `idx_evaluator` (`evaluator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='履职考核配置表';
