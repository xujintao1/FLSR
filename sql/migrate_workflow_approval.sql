-- 流程审批功能迁移脚本
-- 字符集: UTF-8

SET NAMES utf8mb4;

-- ----------------------------
-- 流程定义表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_workflow_def` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '流程ID',
  `workflow_name` varchar(100) NOT NULL COMMENT '流程名称',
  `workflow_code` varchar(50) DEFAULT NULL COMMENT '流程编码',
  `workflow_type` varchar(50) DEFAULT NULL COMMENT '流程类型 entry入职 regular转正 leave_request请假 transfer调转 resign离职',
  `description` varchar(500) DEFAULT NULL COMMENT '流程描述',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_workflow_code` (`workflow_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程定义表';

-- ----------------------------
-- 流程节点表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_workflow_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '节点ID',
  `workflow_id` bigint NOT NULL COMMENT '流程ID',
  `node_name` varchar(100) NOT NULL COMMENT '节点名称',
  `node_type` varchar(50) DEFAULT 'approval' COMMENT '节点类型 start开始 approval审批 cc抄送 end结束',
  `approver_type` varchar(50) DEFAULT NULL COMMENT '审批人类型 user指定用户 role指定角色 dept_leader部门负责人 direct_leader直属领导',
  `approver_ids` varchar(500) DEFAULT NULL COMMENT '审批人ID列表(逗号分隔)',
  `sort_order` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_workflow_id` (`workflow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程节点表';

-- ----------------------------
-- 流程实例表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_workflow_instance` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '实例ID',
  `workflow_def_id` bigint NOT NULL COMMENT '流程定义ID',
  `title` varchar(200) NOT NULL COMMENT '申请标题',
  `applicant_id` bigint NOT NULL COMMENT '申请人ID',
  `target_emp_id` bigint DEFAULT NULL COMMENT '目标员工ID(代他人申请时)',
  `business_id` bigint DEFAULT NULL COMMENT '业务ID',
  `business_type` varchar(50) DEFAULT NULL COMMENT '业务类型',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待审批 approved已通过 rejected已拒绝 withdrawn已撤回',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前节点ID',
  `current_node_order` int DEFAULT 1 COMMENT '当前节点序号',
  `form_data` text COMMENT '表单数据JSON',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_workflow_def_id` (`workflow_def_id`),
  KEY `idx_applicant_id` (`applicant_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程实例表';

-- ----------------------------
-- 流程审批记录表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_workflow_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `instance_id` bigint NOT NULL COMMENT '实例ID',
  `node_id` bigint DEFAULT NULL COMMENT '节点ID',
  `node_name` varchar(100) DEFAULT NULL COMMENT '节点名称',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人ID',
  `approver_name` varchar(50) DEFAULT NULL COMMENT '审批人姓名',
  `action` varchar(20) DEFAULT NULL COMMENT '操作 submit提交 approve同意 reject拒绝 transfer转办 withdraw撤回 return退回',
  `comment` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_instance_id` (`instance_id`),
  KEY `idx_approver_id` (`approver_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程审批记录表';

-- ----------------------------
-- 流程待办表(提高查询效率)
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_workflow_todo` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `instance_id` bigint NOT NULL COMMENT '实例ID',
  `node_id` bigint NOT NULL COMMENT '节点ID',
  `user_id` bigint NOT NULL COMMENT '待办人ID',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待处理 done已处理',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id_status` (`user_id`, `status`),
  KEY `idx_instance_id` (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程待办表';

-- ----------------------------
-- 流程表单字段表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_workflow_form_field` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '字段ID',
  `workflow_id` bigint NOT NULL COMMENT '流程ID',
  `field_name` varchar(100) NOT NULL COMMENT '字段名称',
  `field_key` varchar(100) NOT NULL COMMENT '字段标识',
  `field_type` varchar(50) DEFAULT 'input' COMMENT '字段类型',
  `placeholder` varchar(200) DEFAULT NULL COMMENT '占位提示',
  `default_value` varchar(500) DEFAULT NULL COMMENT '默认值',
  `options` text COMMENT '选项配置JSON',
  `props` text COMMENT '组件属性JSON',
  `is_required` tinyint DEFAULT 0 COMMENT '是否必填',
  `col_span` int DEFAULT 24 COMMENT '列宽',
  `sort_order` int DEFAULT 0 COMMENT '排序',
  `status` tinyint DEFAULT 1 COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_workflow_id` (`workflow_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程表单字段表';

-- ----------------------------
-- 人才库表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_talent_pool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint DEFAULT NULL COMMENT '候选人ID',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `gender` varchar(10) DEFAULT NULL COMMENT '性别',
  `age` int DEFAULT NULL COMMENT '年龄',
  `education` varchar(50) DEFAULT NULL COMMENT '学历',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `work_years` int DEFAULT NULL COMMENT '工作年限',
  `expected_position` varchar(100) DEFAULT NULL COMMENT '期望岗位',
  `expected_salary` varchar(50) DEFAULT NULL COMMENT '期望薪资',
  `current_company` varchar(200) DEFAULT NULL COMMENT '当前公司',
  `current_position` varchar(100) DEFAULT NULL COMMENT '当前职位',
  `skills` varchar(500) DEFAULT NULL COMMENT '技能标签',
  `source` varchar(50) DEFAULT NULL COMMENT '来源渠道',
  `resume_file` varchar(500) DEFAULT NULL COMMENT '简历文件',
  `remark` text COMMENT '备注',
  `status` varchar(20) DEFAULT 'available' COMMENT '状态 available可用 contacted已联系 interviewing面试中 hired已录用',
  `last_contact_time` datetime DEFAULT NULL COMMENT '最后联系时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人才库表';

-- ----------------------------
-- 招聘需求表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_recruit_demand` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `title` varchar(200) NOT NULL COMMENT '需求标题',
  `dept_id` bigint DEFAULT NULL COMMENT '需求部门ID',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID',
  `position_name` varchar(100) NOT NULL COMMENT '招聘岗位',
  `head_count` int DEFAULT 1 COMMENT '招聘人数',
  `urgency` varchar(20) DEFAULT 'normal' COMMENT '紧急程度 urgent紧急 normal一般 low低',
  `education` varchar(50) DEFAULT NULL COMMENT '学历要求',
  `work_years` varchar(50) DEFAULT NULL COMMENT '工作年限要求',
  `salary_min` decimal(10,2) DEFAULT NULL COMMENT '薪资下限',
  `salary_max` decimal(10,2) DEFAULT NULL COMMENT '薪资上限',
  `job_desc` text COMMENT '岗位职责',
  `requirements` text COMMENT '任职要求',
  `applicant_id` bigint DEFAULT NULL COMMENT '申请人ID',
  `status` varchar(20) DEFAULT 'draft' COMMENT '状态 draft草稿 pending待审批 approved已批准 rejected已拒绝 recruiting招聘中 completed已完成 cancelled已取消',
  `workflow_instance_id` bigint DEFAULT NULL COMMENT '审批流程实例ID',
  `approved_time` datetime DEFAULT NULL COMMENT '审批通过时间',
  `deadline` date DEFAULT NULL COMMENT '期望到岗日期',
  `hired_count` int DEFAULT 0 COMMENT '已招人数',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招聘需求表';

-- ----------------------------
-- 转正申请表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_regular_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint NOT NULL COMMENT '候选人/员工ID',
  `employee_name` varchar(50) DEFAULT NULL COMMENT '员工姓名',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position_name` varchar(100) DEFAULT NULL COMMENT '岗位名称',
  `entry_date` date DEFAULT NULL COMMENT '入职日期',
  `probation_end_date` date DEFAULT NULL COMMENT '试用期结束日期',
  `apply_date` date DEFAULT NULL COMMENT '申请转正日期',
  `self_evaluation` text COMMENT '自我评价/试用期总结',
  `work_summary` text COMMENT '工作内容总结',
  `achievements` text COMMENT '工作成果',
  `improvements` text COMMENT '改进计划',
  `dept_opinion` text COMMENT '部门意见',
  `hr_opinion` text COMMENT 'HR意见',
  `status` varchar(20) DEFAULT 'draft' COMMENT '状态 draft草稿 pending待审批 approved已通过 rejected已拒绝',
  `workflow_instance_id` bigint DEFAULT NULL COMMENT '审批流程实例ID',
  `actual_regular_date` date DEFAULT NULL COMMENT '实际转正日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转正申请表';

-- ----------------------------
-- 离职申请表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_resign_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint NOT NULL COMMENT '候选人/员工ID',
  `employee_name` varchar(50) DEFAULT NULL COMMENT '员工姓名',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position_name` varchar(100) DEFAULT NULL COMMENT '岗位名称',
  `entry_date` date DEFAULT NULL COMMENT '入职日期',
  `apply_date` date DEFAULT NULL COMMENT '申请日期',
  `expected_leave_date` date DEFAULT NULL COMMENT '期望离职日期',
  `resign_type` varchar(20) DEFAULT 'voluntary' COMMENT '离职类型 voluntary主动离职 dismissal辞退 retirement退休 other其他',
  `resign_reason` text COMMENT '离职原因',
  `handover_to` varchar(50) DEFAULT NULL COMMENT '工作交接人',
  `handover_status` varchar(20) DEFAULT 'pending' COMMENT '交接状态 pending待交接 in_progress交接中 completed已完成',
  `handover_items` text COMMENT '交接事项JSON',
  `dept_opinion` text COMMENT '部门意见',
  `hr_opinion` text COMMENT 'HR意见',
  `status` varchar(20) DEFAULT 'draft' COMMENT '状态 draft草稿 pending待审批 approved已通过 rejected已拒绝',
  `workflow_instance_id` bigint DEFAULT NULL COMMENT '审批流程实例ID',
  `actual_leave_date` date DEFAULT NULL COMMENT '实际离职日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='离职申请表';

-- ----------------------------
-- 合同续签表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `hr_contract_renewal` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint NOT NULL COMMENT '候选人/员工ID',
  `employee_name` varchar(50) DEFAULT NULL COMMENT '员工姓名',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position_name` varchar(100) DEFAULT NULL COMMENT '岗位名称',
  `current_contract_start` date DEFAULT NULL COMMENT '当前合同开始日期',
  `current_contract_end` date DEFAULT NULL COMMENT '当前合同结束日期',
  `new_contract_start` date DEFAULT NULL COMMENT '新合同开始日期',
  `new_contract_end` date DEFAULT NULL COMMENT '新合同结束日期',
  `contract_years` int DEFAULT 1 COMMENT '续签年限',
  `salary_adjustment` varchar(50) DEFAULT NULL COMMENT '薪资调整',
  `dept_opinion` text COMMENT '部门意见',
  `hr_opinion` text COMMENT 'HR意见',
  `status` varchar(20) DEFAULT 'draft' COMMENT '状态 draft草稿 pending待审批 approved已通过 rejected已拒绝',
  `workflow_instance_id` bigint DEFAULT NULL COMMENT '审批流程实例ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同续签表';
