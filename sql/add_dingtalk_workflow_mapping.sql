-- 钉钉宜搭审批流程映射表
DROP TABLE IF EXISTS `hr_dingtalk_workflow_mapping`;
CREATE TABLE `hr_dingtalk_workflow_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `mapping_name` varchar(100) NOT NULL COMMENT '映射名称',
  `business_type` varchar(50) NOT NULL COMMENT '业务类型: entry入职 leave离职 transfer调岗',
  `dingtalk_process_code` varchar(100) NOT NULL COMMENT '钉钉审批流程编码',
  `dingtalk_app_type` varchar(100) DEFAULT NULL COMMENT '宜搭应用编码(appType)',
  `dingtalk_form_uuid` varchar(100) DEFAULT NULL COMMENT '宜搭表单UUID',
  `condition_rules` text COMMENT '条件规则JSON: [{"field":"deptId","operator":"eq","value":"1"}]',
  `field_mapping` text COMMENT '字段映射JSON: {"name":"TextField_xxx","phone":"TextField_yyy"}',
  `priority` int DEFAULT 0 COMMENT '优先级，数值越大优先级越高',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_business_type` (`business_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钉钉审批流程映射配置表';

-- 钉钉审批实例关联表
DROP TABLE IF EXISTS `hr_dingtalk_instance`;
CREATE TABLE `hr_dingtalk_instance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `local_instance_id` bigint DEFAULT NULL COMMENT '本地流程实例ID',
  `business_type` varchar(50) NOT NULL COMMENT '业务类型',
  `business_id` bigint NOT NULL COMMENT '业务ID(如员工ID)',
  `dingtalk_process_instance_id` varchar(100) DEFAULT NULL COMMENT '钉钉审批实例ID',
  `dingtalk_process_code` varchar(100) DEFAULT NULL COMMENT '钉钉流程编码',
  `applicant_user_id` varchar(100) DEFAULT NULL COMMENT '申请人钉钉UserID',
  `applicant_name` varchar(50) DEFAULT NULL COMMENT '申请人姓名',
  `title` varchar(200) DEFAULT NULL COMMENT '审批标题',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态: pending待审批 running审批中 approved已通过 rejected已拒绝 canceled已取消',
  `result` varchar(20) DEFAULT NULL COMMENT '审批结果: agree同意 refuse拒绝',
  `form_data` text COMMENT '提交的表单数据JSON',
  `callback_data` text COMMENT '钉钉回调数据JSON',
  `sync_status` varchar(20) DEFAULT 'pending' COMMENT '同步状态: pending待同步 synced已同步 failed失败',
  `sync_message` varchar(500) DEFAULT NULL COMMENT '同步消息',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_local_instance` (`local_instance_id`),
  KEY `idx_dingtalk_instance` (`dingtalk_process_instance_id`),
  KEY `idx_business` (`business_type`, `business_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钉钉审批实例关联表';

-- 钉钉审批记录表
DROP TABLE IF EXISTS `hr_dingtalk_approval_record`;
CREATE TABLE `hr_dingtalk_approval_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `instance_id` bigint NOT NULL COMMENT '关联hr_dingtalk_instance的ID',
  `dingtalk_task_id` varchar(100) DEFAULT NULL COMMENT '钉钉任务ID',
  `activity_id` varchar(100) DEFAULT NULL COMMENT '活动ID',
  `activity_name` varchar(100) DEFAULT NULL COMMENT '节点名称',
  `approver_user_id` varchar(100) DEFAULT NULL COMMENT '审批人钉钉UserID',
  `approver_name` varchar(50) DEFAULT NULL COMMENT '审批人姓名',
  `task_status` varchar(20) DEFAULT NULL COMMENT '任务状态',
  `task_result` varchar(20) DEFAULT NULL COMMENT '任务结果: AGREE REFUSE',
  `remark` text COMMENT '审批意见',
  `operate_time` datetime DEFAULT NULL COMMENT '操作时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_instance_id` (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钉钉审批记录表';

-- 插入示例映射配置
INSERT INTO `hr_dingtalk_workflow_mapping` (`mapping_name`, `business_type`, `dingtalk_process_code`, `condition_rules`, `field_mapping`, `priority`, `remark`) VALUES
('入职审批-默认', 'entry', 'PROC-XXXXXX-XXXXX', '[]', '{"name":"TextField_name","phone":"TextField_phone","deptName":"TextField_dept","positionName":"TextField_position","entryDate":"DateField_entryDate"}', 10, '入职审批默认流程'),
('入职审批-技术部', 'entry', 'PROC-TECH-XXXXX', '[{"field":"deptId","operator":"eq","value":"4"}]', '{"name":"TextField_name","phone":"TextField_phone","deptName":"TextField_dept","positionName":"TextField_position","entryDate":"DateField_entryDate"}', 20, '技术部入职专用流程');
