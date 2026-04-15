-- 流程管理增强迁移脚本
-- 添加流程节点配置表

SET NAMES utf8mb4;

-- ----------------------------
-- 流程节点配置表
-- ----------------------------
DROP TABLE IF EXISTS `sys_workflow_node`;
CREATE TABLE `sys_workflow_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '节点ID',
  `workflow_id` bigint NOT NULL COMMENT '流程定义ID',
  `node_name` varchar(100) NOT NULL COMMENT '节点名称',
  `node_type` varchar(50) DEFAULT 'approve' COMMENT '节点类型 start开始 approve审批 notify通知 end结束',
  `approver_type` varchar(50) DEFAULT 'user' COMMENT '审批人类型 user指定用户 role指定角色 dept部门负责人 leader直属领导',
  `approver_ids` varchar(500) DEFAULT NULL COMMENT '审批人ID(多个逗号分隔)',
  `approver_names` varchar(500) DEFAULT NULL COMMENT '审批人名称(冗余)',
  `sort_order` int DEFAULT 0 COMMENT '节点顺序',
  `is_required` tinyint DEFAULT 1 COMMENT '是否必须审批 0否 1是',
  `timeout_hours` int DEFAULT NULL COMMENT '超时时间(小时)',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_workflow_id` (`workflow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程节点配置表';

-- ----------------------------
-- 更新流程定义表，添加更多字段（忽略已存在的列错误）
-- ----------------------------
SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_def' AND COLUMN_NAME = 'workflow_code') = 0,
  'ALTER TABLE hr_workflow_def ADD COLUMN workflow_code varchar(50) DEFAULT NULL COMMENT ''流程编码'' AFTER workflow_name',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_def' AND COLUMN_NAME = 'business_type') = 0,
  'ALTER TABLE hr_workflow_def ADD COLUMN business_type varchar(50) DEFAULT NULL COMMENT ''业务类型'' AFTER workflow_type',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_def' AND COLUMN_NAME = 'version') = 0,
  'ALTER TABLE hr_workflow_def ADD COLUMN version int DEFAULT 1 COMMENT ''版本号'' AFTER description',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_def' AND COLUMN_NAME = 'update_time') = 0,
  'ALTER TABLE hr_workflow_def ADD COLUMN update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER create_time',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 更新流程实例表
-- ----------------------------
SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_instance' AND COLUMN_NAME = 'current_node_id') = 0,
  'ALTER TABLE hr_workflow_instance ADD COLUMN current_node_id bigint DEFAULT NULL COMMENT ''当前节点ID'' AFTER status',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_instance' AND COLUMN_NAME = 'business_id') = 0,
  'ALTER TABLE hr_workflow_instance ADD COLUMN business_id bigint DEFAULT NULL COMMENT ''关联业务ID'' AFTER target_emp_id',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_instance' AND COLUMN_NAME = 'business_type') = 0,
  'ALTER TABLE hr_workflow_instance ADD COLUMN business_type varchar(50) DEFAULT NULL COMMENT ''业务类型'' AFTER business_id',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 更新流程审批记录表
-- ----------------------------
SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_record' AND COLUMN_NAME = 'node_id') = 0,
  'ALTER TABLE hr_workflow_record ADD COLUMN node_id bigint DEFAULT NULL COMMENT ''节点ID'' AFTER instance_id',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_record' AND COLUMN_NAME = 'node_name') = 0,
  'ALTER TABLE hr_workflow_record ADD COLUMN node_name varchar(100) DEFAULT NULL COMMENT ''节点名称'' AFTER node_id',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hr_workflow_record' AND COLUMN_NAME = 'approver_name') = 0,
  'ALTER TABLE hr_workflow_record ADD COLUMN approver_name varchar(50) DEFAULT NULL COMMENT ''审批人姓名'' AFTER approver_id',
  'SELECT 1'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 插入默认流程定义
-- ----------------------------
INSERT INTO `hr_workflow_def` (`workflow_name`, `workflow_code`, `workflow_type`, `business_type`, `description`, `status`) VALUES
('入职审批流程', 'ENTRY_APPROVAL', 'entry', 'candidate', '候选人入职审批流程', 1),
('转正审批流程', 'REGULAR_APPROVAL', 'regular', 'employee', '员工试用期转正审批', 1),
('离职审批流程', 'RESIGN_APPROVAL', 'leave', 'employee', '员工离职审批流程', 1),
('请假审批流程', 'LEAVE_APPROVAL', 'leave_request', 'leave', '员工请假审批流程', 1);

