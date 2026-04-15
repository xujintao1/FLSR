SET NAMES utf8mb4;

-- ----------------------------
-- 流程表单字段配置表
-- ----------------------------
DROP TABLE IF EXISTS `sys_workflow_form_field`;
CREATE TABLE `sys_workflow_form_field` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '字段ID',
  `workflow_id` bigint NOT NULL COMMENT '流程定义ID',
  `field_name` varchar(100) NOT NULL COMMENT '字段名称',
  `field_key` varchar(100) NOT NULL COMMENT '字段标识',
  `field_type` varchar(50) NOT NULL COMMENT '字段类型 input/textarea/select/radio/checkbox/date/upload/number',
  `placeholder` varchar(200) DEFAULT NULL COMMENT '占位提示',
  `default_value` varchar(500) DEFAULT NULL COMMENT '默认值',
  `options` text COMMENT '选项配置(JSON格式，用于select/radio/checkbox)',
  `is_required` tinyint DEFAULT 0 COMMENT '是否必填 0否 1是',
  `validation_rules` varchar(500) DEFAULT NULL COMMENT '验证规则(JSON格式)',
  `sort_order` int DEFAULT 0 COMMENT '排序',
  `col_span` int DEFAULT 24 COMMENT '列宽(1-24)',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_workflow_id` (`workflow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程表单字段配置表';
