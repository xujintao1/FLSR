-- 文件共享管理系统数据库初始化脚本
-- 字符集: UTF-8

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 用户表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT '密码',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `role_id` bigint DEFAULT NULL COMMENT '角色ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ----------------------------
-- 部门表
-- ----------------------------
DROP TABLE IF EXISTS `sys_dept`;
CREATE TABLE `sys_dept` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门ID',
  `dept_name` varchar(100) NOT NULL COMMENT '部门名称',
  `parent_id` bigint DEFAULT 0 COMMENT '父部门ID',
  `sort` int DEFAULT 0 COMMENT '排序',
  `leader` varchar(50) DEFAULT NULL COMMENT '负责人',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

-- ----------------------------
-- 背景调查表
-- ----------------------------
DROP TABLE IF EXISTS `hr_background_check`;
CREATE TABLE `hr_background_check` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `education_file` varchar(500) DEFAULT NULL COMMENT '学历认证文件',
  `education_file_name` varchar(200) DEFAULT NULL COMMENT '学历认证文件名',
  `education_status` varchar(20) DEFAULT 'pending' COMMENT '学历认证状态',
  `education_remark` varchar(500) DEFAULT NULL COMMENT '学历认证备注',
  `background_file` varchar(500) DEFAULT NULL COMMENT '背景调查文件',
  `background_file_name` varchar(200) DEFAULT NULL COMMENT '背景调查文件名',
  `background_status` varchar(20) DEFAULT 'pending' COMMENT '背景调查状态',
  `background_remark` varchar(500) DEFAULT NULL COMMENT '背景调查备注',
  `result` varchar(20) DEFAULT 'pending' COMMENT '调查结果',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='背景调查表';

-- ----------------------------
-- 面试评价表
-- ----------------------------
DROP TABLE IF EXISTS `hr_interview`;
CREATE TABLE `hr_interview` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `hr_review` text COMMENT 'HR资格审查意见',
  `hr_review_sign` varchar(50) DEFAULT NULL COMMENT 'HR签名',
  `dept_evaluation` text COMMENT '用人部门面试评估',
  `dept_interviewer_sign` varchar(50) DEFAULT NULL COMMENT '用人部门面试官签名',
  `hr_evaluation` text COMMENT 'HR面试评估',
  `hr_interviewer_sign` varchar(50) DEFAULT NULL COMMENT 'HR面试官签名',
  `leader_opinion` text COMMENT '分管领导意见',
  `vice_president_opinion` text COMMENT '集团副总(HR)意见',
  `hire_position` varchar(100) DEFAULT NULL COMMENT '录用岗位',
  `entry_date` varchar(20) DEFAULT NULL COMMENT '入职日期',
  `probation_months` int DEFAULT 3 COMMENT '试用期月数',
  `probation_start` varchar(20) DEFAULT NULL COMMENT '试用期开始日期',
  `probation_end` varchar(20) DEFAULT NULL COMMENT '试用期结束日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试评价表';

-- ----------------------------
-- 岗位表
-- ----------------------------
DROP TABLE IF EXISTS `sys_position`;
CREATE TABLE `sys_position` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
  `position_name` varchar(100) NOT NULL COMMENT '岗位名称',
  `position_code` varchar(50) DEFAULT NULL COMMENT '岗位编码',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID(一级部门)',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门ID',
  `position_level` varchar(50) DEFAULT NULL COMMENT '岗位级别',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位表';

-- ----------------------------
-- 角色表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `status` tinyint DEFAULT 1 COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ----------------------------
-- 菜单权限表
-- ----------------------------
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint DEFAULT 0 COMMENT '父菜单ID',
  `path` varchar(200) DEFAULT NULL COMMENT '路由路径',
  `component` varchar(200) DEFAULT NULL COMMENT '组件路径',
  `icon` varchar(100) DEFAULT NULL COMMENT '图标',
  `sort` int DEFAULT 0 COMMENT '排序',
  `menu_type` char(1) DEFAULT 'M' COMMENT '类型 M目录 C菜单 F按钮',
  `visible` tinyint DEFAULT 1 COMMENT '是否可见',
  `perms` varchar(100) DEFAULT NULL COMMENT '权限标识',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单权限表';

-- ----------------------------
-- 角色菜单关联表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu` (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- ============================================
-- 基本信息模块 - 项目管理
-- ============================================

-- ----------------------------
-- 项目表
-- ----------------------------
DROP TABLE IF EXISTS `biz_project`;
CREATE TABLE `biz_project` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '项目ID',
  `project_name` varchar(200) NOT NULL COMMENT '项目名称',
  `project_code` varchar(50) DEFAULT NULL COMMENT '项目编号',
  `project_type` varchar(50) DEFAULT NULL COMMENT '项目类型',
  `manager_id` bigint DEFAULT NULL COMMENT '项目经理ID',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending进行中 completed已完成 suspended暂停',
  `budget` decimal(12,2) DEFAULT NULL COMMENT '项目预算',
  `description` text COMMENT '项目描述',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目表';

-- ----------------------------
-- 项目成员表
-- ----------------------------
DROP TABLE IF EXISTS `biz_project_member`;
CREATE TABLE `biz_project_member` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL COMMENT '项目ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role` varchar(50) DEFAULT NULL COMMENT '项目角色',
  `join_date` date DEFAULT NULL COMMENT '加入日期',
  `leave_date` date DEFAULT NULL COMMENT '离开日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目成员表';

-- ============================================
-- 人力系统模块
-- ============================================

-- ----------------------------
-- 员工花名册
-- ----------------------------
DROP TABLE IF EXISTS `hr_employee`;
CREATE TABLE `hr_employee` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '员工ID',
  `emp_no` varchar(50) NOT NULL COMMENT '工号',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `gender` char(1) DEFAULT NULL COMMENT '性别 M男 F女',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号',
  `birthday` date DEFAULT NULL COMMENT '出生日期',
  `ethnicity` varchar(20) DEFAULT NULL COMMENT '民族',
  `id_card_address` varchar(255) DEFAULT NULL COMMENT '身份证地址',
  `id_card_expiry` date DEFAULT NULL COMMENT '证件有效期',
  `id_card_front` varchar(255) DEFAULT NULL COMMENT '身份证正面图片',
  `id_card_back` varchar(255) DEFAULT NULL COMMENT '身份证反面图片',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `address` varchar(255) DEFAULT NULL COMMENT '现住址',
  `marital_status` varchar(20) DEFAULT NULL COMMENT '婚姻状况 single未婚 married已婚 divorced离异',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position` varchar(100) DEFAULT NULL COMMENT '职位',
  `work_location` varchar(100) DEFAULT NULL COMMENT '办公地点',
  `entry_date` date DEFAULT NULL COMMENT '入职日期',
  `regular_date` date DEFAULT NULL COMMENT '转正日期',
  `leave_date` date DEFAULT NULL COMMENT '离职日期',
  `contract_start` date DEFAULT NULL COMMENT '合同开始日期',
  `contract_end` date DEFAULT NULL COMMENT '合同结束日期',
  `education` varchar(50) DEFAULT NULL COMMENT '学历',
  `school` varchar(100) DEFAULT NULL COMMENT '毕业院校',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `emergency_contact` varchar(50) DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(20) DEFAULT NULL COMMENT '紧急联系电话',
  `status` varchar(20) DEFAULT 'active' COMMENT '状态 active在职 probation试用期 resigned离职',
  `user_id` bigint DEFAULT NULL COMMENT '关联用户ID',
  `avatar` varchar(255) DEFAULT NULL COMMENT '照片',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_no` (`emp_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工花名册';

-- ----------------------------
-- 流程定义表
-- ----------------------------
DROP TABLE IF EXISTS `hr_workflow_def`;
CREATE TABLE `hr_workflow_def` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `workflow_name` varchar(100) NOT NULL COMMENT '流程名称',
  `workflow_type` varchar(50) NOT NULL COMMENT '流程类型 entry入职 leave离职 transfer调岗 regular转正',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `status` tinyint DEFAULT 1 COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程定义表';

-- ----------------------------
-- 流程实例表
-- ----------------------------
DROP TABLE IF EXISTS `hr_workflow_instance`;
CREATE TABLE `hr_workflow_instance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `workflow_def_id` bigint NOT NULL COMMENT '流程定义ID',
  `title` varchar(200) NOT NULL COMMENT '流程标题',
  `applicant_id` bigint NOT NULL COMMENT '申请人ID',
  `target_emp_id` bigint DEFAULT NULL COMMENT '目标员工ID',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待审批 approved已通过 rejected已拒绝',
  `form_data` json DEFAULT NULL COMMENT '表单数据',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_applicant` (`applicant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程实例表';

-- ----------------------------
-- 流程审批记录表
-- ----------------------------
DROP TABLE IF EXISTS `hr_workflow_record`;
CREATE TABLE `hr_workflow_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `instance_id` bigint NOT NULL COMMENT '流程实例ID',
  `approver_id` bigint NOT NULL COMMENT '审批人ID',
  `action` varchar(20) NOT NULL COMMENT '操作 approve通过 reject拒绝',
  `comment` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_instance` (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程审批记录表';

-- ----------------------------
-- 班次表
-- ----------------------------
DROP TABLE IF EXISTS `hr_shift`;
CREATE TABLE `hr_shift` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `shift_name` varchar(50) NOT NULL COMMENT '班次名称',
  `shift_code` varchar(20) NOT NULL COMMENT '班次编码',
  `start_time` time NOT NULL COMMENT '上班时间',
  `end_time` time NOT NULL COMMENT '下班时间',
  `late_minutes` int DEFAULT 0 COMMENT '迟到容忍分钟',
  `early_minutes` int DEFAULT 0 COMMENT '早退容忍分钟',
  `work_hours` decimal(4,2) DEFAULT NULL COMMENT '工作时长',
  `status` tinyint DEFAULT 1,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班次表';

-- ----------------------------
-- 考勤排班表
-- ----------------------------
DROP TABLE IF EXISTS `hr_schedule`;
CREATE TABLE `hr_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `schedule_date` date NOT NULL COMMENT '排班日期',
  `shift_id` bigint DEFAULT NULL COMMENT '班次ID',
  `is_rest` tinyint DEFAULT 0 COMMENT '是否休息 0否 1是',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_date` (`emp_id`, `schedule_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤排班表';

-- ----------------------------
-- 考勤记录表
-- ----------------------------
DROP TABLE IF EXISTS `hr_attendance`;
CREATE TABLE `hr_attendance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `attendance_date` date NOT NULL COMMENT '考勤日期',
  `check_in_time` datetime DEFAULT NULL COMMENT '签到时间',
  `check_out_time` datetime DEFAULT NULL COMMENT '签退时间',
  `status` varchar(20) DEFAULT 'normal' COMMENT '状态 normal正常 late迟到 early早退 absent缺勤',
  `work_hours` decimal(4,2) DEFAULT NULL COMMENT '实际工时',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_date` (`emp_id`, `attendance_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤记录表';

-- ----------------------------
-- 招聘候选人表
-- ----------------------------
DROP TABLE IF EXISTS `hr_candidate`;
CREATE TABLE `hr_candidate` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '候选人ID',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `gender` char(1) DEFAULT NULL COMMENT '性别 M男 F女',
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号',
  `birthday` date DEFAULT NULL COMMENT '出生日期',
  `education` varchar(50) DEFAULT NULL COMMENT '学历',
  `school` varchar(100) DEFAULT NULL COMMENT '毕业院校',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `work_years` int DEFAULT 0 COMMENT '工作年限',
  `current_company` varchar(200) DEFAULT NULL COMMENT '当前公司',
  `current_position` varchar(100) DEFAULT NULL COMMENT '当前职位',
  `apply_position` varchar(100) DEFAULT NULL COMMENT '应聘职位',
  `apply_dept_id` bigint DEFAULT NULL COMMENT '应聘部门ID',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID（用户选择的项目）',
  `expected_salary` varchar(50) DEFAULT NULL COMMENT '期望薪资',
  `source` varchar(50) DEFAULT NULL COMMENT '来源 website官网 boss招聘平台 internal内推 headhunt猎头',
  `referrer` varchar(50) DEFAULT NULL COMMENT '推荐人',
  `resume_url` varchar(255) DEFAULT NULL COMMENT '简历附件',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待处理 interviewing面试中 offered已发offer onboarding入职中 hired已入职 rejected已淘汰 withdrawn已撤回',
  `current_step` int DEFAULT 1 COMMENT '当前步骤 1面试邀约 2面试记录 3背景调查 4入职Offer 5入职办理 6转正办理 7续签办理 8离职办理',
  `emp_id` bigint DEFAULT NULL COMMENT '关联员工ID(入职后)',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招聘候选人表';

-- ----------------------------
-- 招聘渠道来源表
-- ----------------------------
DROP TABLE IF EXISTS `hr_recruit_source`;
CREATE TABLE `hr_recruit_source` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `source_name` varchar(50) NOT NULL COMMENT '渠道名称',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招聘渠道来源表';

INSERT INTO `hr_recruit_source` (`source_name`, `sort`) VALUES
('官网', 1), ('BOSS直聘', 2), ('智联招聘', 3), ('前程无忧', 4), ('内部推荐', 5), ('猎头', 6);

-- ----------------------------
-- 邀约人表
-- ----------------------------
DROP TABLE IF EXISTS `hr_inviter`;
CREATE TABLE `hr_inviter` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `inviter_name` varchar(50) NOT NULL COMMENT '邀约人姓名',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邀约人表';

-- ----------------------------
-- 银行表
-- ----------------------------
DROP TABLE IF EXISTS `hr_bank`;
CREATE TABLE `hr_bank` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `bank_name` varchar(50) NOT NULL COMMENT '银行名称',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='银行表';

INSERT INTO `hr_bank` (`bank_name`, `sort`) VALUES
('中国银行', 1), ('工商银行', 2), ('建设银行', 3), ('农业银行', 4), ('交通银行', 5), 
('招商银行', 6), ('浦发银行', 7), ('民生银行', 8), ('中信银行', 9), ('光大银行', 10), ('邮储银行', 11);

-- ----------------------------
-- 面试邀约表
-- ----------------------------
DROP TABLE IF EXISTS `hr_interview_invite`;
CREATE TABLE `hr_interview_invite` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `interview_time` datetime DEFAULT NULL COMMENT '面试时间',
  `interview_type` varchar(20) DEFAULT 'onsite' COMMENT '面试形式 onsite现场 phone电话 video视频',
  `interview_address` varchar(255) DEFAULT NULL COMMENT '面试地址',
  `interviewer_ids` varchar(255) DEFAULT NULL COMMENT '面试官ID(多个逗号分隔)',
  `inviter_id` bigint DEFAULT NULL COMMENT '邀约人ID',
  `inviter_name` varchar(50) DEFAULT NULL COMMENT '邀约人姓名(手输)',
  `contact_status` varchar(20) DEFAULT 'pending' COMMENT '联系状态 pending待联系 contacted已联系 confirmed已确认 cancelled已取消',
  `contact_time` datetime DEFAULT NULL COMMENT '联系时间',
  `contact_remark` varchar(500) DEFAULT NULL COMMENT '联系备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试邀约表';

-- ----------------------------
-- 面试记录表
-- ----------------------------
DROP TABLE IF EXISTS `hr_interview_record`;
CREATE TABLE `hr_interview_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `interview_round` int DEFAULT 1 COMMENT '面试轮次',
  `interview_time` datetime DEFAULT NULL COMMENT '面试时间',
  `interviewer_id` bigint DEFAULT NULL COMMENT '面试官ID',
  `interviewer_name` varchar(50) DEFAULT NULL COMMENT '面试官姓名',
  `professional_score` int DEFAULT NULL COMMENT '专业能力分(1-10)',
  `communication_score` int DEFAULT NULL COMMENT '沟通能力分(1-10)',
  `logic_score` int DEFAULT NULL COMMENT '逻辑思维分(1-10)',
  `attitude_score` int DEFAULT NULL COMMENT '工作态度分(1-10)',
  `overall_score` int DEFAULT NULL COMMENT '综合评分(1-10)',
  `evaluation` text COMMENT '面试评价',
  `result` varchar(20) DEFAULT 'pending' COMMENT '面试结果 pending待定 pass通过 fail不通过',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试记录表';

-- ----------------------------
-- 背景调查表
-- ----------------------------
DROP TABLE IF EXISTS `hr_background_check`;
CREATE TABLE `hr_background_check` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `check_date` date DEFAULT NULL COMMENT '调查日期',
  `check_agency` varchar(200) DEFAULT NULL COMMENT '调查机构',
  `edu_verified` tinyint DEFAULT 0 COMMENT '学历是否验证 0否 1是',
  `work_verified` tinyint DEFAULT 0 COMMENT '工作经历是否验证 0否 1是',
  `criminal_check` tinyint DEFAULT 0 COMMENT '无犯罪记录 0否 1是',
  `credit_check` tinyint DEFAULT 0 COMMENT '征信正常 0否 1是',
  `result` varchar(20) DEFAULT 'pending' COMMENT '调查结果 pending进行中 pass通过 fail不通过',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='背景调查表';

-- ----------------------------
-- 入职Offer表
-- ----------------------------
DROP TABLE IF EXISTS `hr_offer`;
CREATE TABLE `hr_offer` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position_name` varchar(100) DEFAULT NULL COMMENT '岗位名称',
  `bank_name` varchar(100) DEFAULT NULL COMMENT '开户银行',
  `handler_name` varchar(50) DEFAULT NULL COMMENT '办理人',
  `handler_phone` varchar(20) DEFAULT NULL COMMENT '办理人电话',
  `handle_date` varchar(20) DEFAULT NULL COMMENT '办理日期',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入职Offer表';

-- ----------------------------
-- 入职办理表
-- ----------------------------
DROP TABLE IF EXISTS `hr_onboarding`;
CREATE TABLE `hr_onboarding` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `emp_id` bigint DEFAULT NULL COMMENT '员工ID',
  `entry_date` date DEFAULT NULL COMMENT '实际入职日期',
  `id_card_check` tinyint DEFAULT 0 COMMENT '身份证已收 0否 1是',
  `edu_cert_check` tinyint DEFAULT 0 COMMENT '学历证书已收 0否 1是',
  `photo_check` tinyint DEFAULT 0 COMMENT '照片已收 0否 1是',
  `bank_card_check` tinyint DEFAULT 0 COMMENT '银行卡已收 0否 1是',
  `contract_signed` tinyint DEFAULT 0 COMMENT '合同已签 0否 1是',
  `equipment_issued` tinyint DEFAULT 0 COMMENT '设备已发 0否 1是',
  `account_created` tinyint DEFAULT 0 COMMENT '账号已开 0否 1是',
  `training_completed` tinyint DEFAULT 0 COMMENT '入职培训已完成 0否 1是',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending进行中 completed已完成',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入职办理表';

-- ----------------------------
-- 转正办理表
-- ----------------------------
DROP TABLE IF EXISTS `hr_regularization`;
CREATE TABLE `hr_regularization` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `probation_start` date DEFAULT NULL COMMENT '试用期开始',
  `probation_end` date DEFAULT NULL COMMENT '试用期结束',
  `apply_date` date DEFAULT NULL COMMENT '申请日期',
  `self_evaluation` text COMMENT '自我评价',
  `leader_evaluation` text COMMENT '领导评价',
  `leader_id` bigint DEFAULT NULL COMMENT '领导ID',
  `hr_opinion` text COMMENT 'HR意见',
  `result` varchar(20) DEFAULT 'pending' COMMENT '结果 pending待审批 approved已通过 rejected已拒绝 extended延期',
  `extend_months` int DEFAULT NULL COMMENT '延期月数',
  `regular_date` date DEFAULT NULL COMMENT '转正日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转正办理表';

-- ----------------------------
-- 合同续签表
-- ----------------------------
DROP TABLE IF EXISTS `hr_contract_renewal`;
CREATE TABLE `hr_contract_renewal` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `old_contract_end` date DEFAULT NULL COMMENT '原合同到期日',
  `new_contract_start` date DEFAULT NULL COMMENT '新合同开始日',
  `new_contract_end` date DEFAULT NULL COMMENT '新合同结束日',
  `contract_type` varchar(20) DEFAULT 'fixed' COMMENT '合同类型 fixed固定期限 indefinite无固定期限',
  `salary_adjust` decimal(10,2) DEFAULT NULL COMMENT '薪资调整',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待签 signed已签 rejected已拒绝',
  `sign_date` date DEFAULT NULL COMMENT '签订日期',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同续签表';

-- ----------------------------
-- 离职办理表
-- ----------------------------
DROP TABLE IF EXISTS `hr_resignation`;
CREATE TABLE `hr_resignation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `apply_date` date DEFAULT NULL COMMENT '申请日期',
  `resign_type` varchar(20) DEFAULT 'voluntary' COMMENT '离职类型 voluntary主动 involuntary被动 retire退休 contract合同到期',
  `resign_reason` text COMMENT '离职原因',
  `last_work_date` date DEFAULT NULL COMMENT '最后工作日',
  `handover_to` bigint DEFAULT NULL COMMENT '工作交接人ID',
  `handover_status` tinyint DEFAULT 0 COMMENT '工作交接完成 0否 1是',
  `equipment_returned` tinyint DEFAULT 0 COMMENT '设备已归还 0否 1是',
  `account_disabled` tinyint DEFAULT 0 COMMENT '账号已停用 0否 1是',
  `salary_settled` tinyint DEFAULT 0 COMMENT '薪资已结算 0否 1是',
  `certificate_issued` tinyint DEFAULT 0 COMMENT '离职证明已开 0否 1是',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending进行中 completed已完成',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='离职办理表';

-- ----------------------------
-- 薪酬福利表
-- ----------------------------
DROP TABLE IF EXISTS `hr_salary`;
CREATE TABLE `hr_salary` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `month` varchar(10) NOT NULL COMMENT '薪资月份 如2024-12',
  `base_salary` decimal(10,2) DEFAULT 0 COMMENT '基本工资',
  `position_salary` decimal(10,2) DEFAULT 0 COMMENT '岗位工资',
  `performance_salary` decimal(10,2) DEFAULT 0 COMMENT '绩效工资',
  `overtime_pay` decimal(10,2) DEFAULT 0 COMMENT '加班费',
  `bonus` decimal(10,2) DEFAULT 0 COMMENT '奖金',
  `allowance` decimal(10,2) DEFAULT 0 COMMENT '补贴',
  `social_insurance` decimal(10,2) DEFAULT 0 COMMENT '社保扣款',
  `housing_fund` decimal(10,2) DEFAULT 0 COMMENT '公积金扣款',
  `tax` decimal(10,2) DEFAULT 0 COMMENT '个税',
  `other_deduction` decimal(10,2) DEFAULT 0 COMMENT '其他扣款',
  `net_salary` decimal(10,2) DEFAULT 0 COMMENT '实发工资',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_month` (`emp_id`, `month`),
  KEY `idx_month` (`month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪酬福利表';

-- ----------------------------
-- 履职考核表
-- ----------------------------
DROP TABLE IF EXISTS `hr_performance`;
CREATE TABLE `hr_performance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `period` varchar(20) NOT NULL COMMENT '考核周期 如2024-12',
  `position` varchar(100) DEFAULT NULL COMMENT '职务',
  `task_list` text COMMENT '工作任务清单JSON',
  `task_person` varchar(50) DEFAULT NULL COMMENT '任务人',
  `evaluator` varchar(50) DEFAULT NULL COMMENT '评价人',
  `total_score` decimal(5,2) DEFAULT NULL COMMENT '合计得分',
  `status` varchar(20) DEFAULT 'draft' COMMENT '状态 draft草稿 submitted已提交 completed已完成',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_period` (`emp_id`, `period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='履职考核表';

-- ============================================
-- 行政系统模块
-- ============================================

-- ----------------------------
-- 假勤申请表
-- ----------------------------
DROP TABLE IF EXISTS `admin_leave`;
CREATE TABLE `admin_leave` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `leave_type` varchar(20) NOT NULL COMMENT '类型 annual年假 sick病假 personal事假 marriage婚假 maternity产假 overtime加班 business出差',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `duration` decimal(5,2) DEFAULT NULL COMMENT '时长(天/小时)',
  `reason` varchar(500) DEFAULT NULL COMMENT '原因',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待审批 approved已通过 rejected已拒绝',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(255) DEFAULT NULL COMMENT '审批备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='假勤申请表';

-- ----------------------------
-- 仓库物资分类表
-- ----------------------------
DROP TABLE IF EXISTS `admin_warehouse_category`;
CREATE TABLE `admin_warehouse_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_name` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id` bigint DEFAULT 0 COMMENT '父分类ID',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库物资分类表';

-- ----------------------------
-- 仓库物资表
-- ----------------------------
DROP TABLE IF EXISTS `admin_warehouse_item`;
CREATE TABLE `admin_warehouse_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_code` varchar(50) NOT NULL COMMENT '物资编码',
  `item_name` varchar(100) NOT NULL COMMENT '物资名称',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `spec` varchar(100) DEFAULT NULL COMMENT '规格型号',
  `unit` varchar(20) DEFAULT NULL COMMENT '单位',
  `stock` int DEFAULT 0 COMMENT '库存数量',
  `warning_stock` int DEFAULT 10 COMMENT '预警库存',
  `price` decimal(10,2) DEFAULT NULL COMMENT '单价',
  `location` varchar(100) DEFAULT NULL COMMENT '存放位置',
  `status` tinyint DEFAULT 1 COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_item_code` (`item_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库物资表';

-- ----------------------------
-- 仓库出入库记录表
-- ----------------------------
DROP TABLE IF EXISTS `admin_warehouse_record`;
CREATE TABLE `admin_warehouse_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL COMMENT '物资ID',
  `record_type` varchar(10) NOT NULL COMMENT '类型 in入库 out出库',
  `quantity` int NOT NULL COMMENT '数量',
  `operator_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `applicant_id` bigint DEFAULT NULL COMMENT '申请人ID',
  `reason` varchar(255) DEFAULT NULL COMMENT '原因',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_item_id` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库出入库记录表';

-- ----------------------------
-- 证照管理表
-- ----------------------------
DROP TABLE IF EXISTS `admin_certificate`;
CREATE TABLE `admin_certificate` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cert_name` varchar(100) NOT NULL COMMENT '证照名称',
  `cert_type` varchar(50) DEFAULT NULL COMMENT '证照类型',
  `cert_no` varchar(100) DEFAULT NULL COMMENT '证照编号',
  `issue_date` date DEFAULT NULL COMMENT '发证日期',
  `expire_date` date DEFAULT NULL COMMENT '到期日期',
  `issue_org` varchar(200) DEFAULT NULL COMMENT '发证机关',
  `keeper_id` bigint DEFAULT NULL COMMENT '保管人ID',
  `location` varchar(100) DEFAULT NULL COMMENT '存放位置',
  `file_url` varchar(255) DEFAULT NULL COMMENT '扫描件URL',
  `remind_days` int DEFAULT 30 COMMENT '提前提醒天数',
  `status` tinyint DEFAULT 1 COMMENT '状态 1有效 0失效',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='证照管理表';

-- ----------------------------
-- 管培生表
-- ----------------------------
DROP TABLE IF EXISTS `admin_trainee`;
CREATE TABLE `admin_trainee` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `batch` varchar(50) DEFAULT NULL COMMENT '批次',
  `mentor_id` bigint DEFAULT NULL COMMENT '导师ID',
  `start_date` date DEFAULT NULL COMMENT '培养开始日期',
  `end_date` date DEFAULT NULL COMMENT '培养结束日期',
  `current_stage` varchar(50) DEFAULT NULL COMMENT '当前阶段',
  `status` varchar(20) DEFAULT 'training' COMMENT '状态 training培养中 completed已结业 terminated终止',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管培生表';

-- ----------------------------
-- 管培生培养计划表
-- ----------------------------
DROP TABLE IF EXISTS `admin_trainee_plan`;
CREATE TABLE `admin_trainee_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `trainee_id` bigint NOT NULL COMMENT '管培生ID',
  `stage` varchar(50) NOT NULL COMMENT '培养阶段',
  `dept_id` bigint DEFAULT NULL COMMENT '轮岗部门ID',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `target` text COMMENT '培养目标',
  `assessment` text COMMENT '考核结果',
  `score` decimal(5,2) DEFAULT NULL COMMENT '评分',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_trainee_id` (`trainee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管培生培养计划表';

-- ============================================
-- 考试培训模块
-- ============================================

-- ----------------------------
-- 课程分类表
-- ----------------------------
DROP TABLE IF EXISTS `train_course_category`;
CREATE TABLE `train_course_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_name` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id` bigint DEFAULT 0 COMMENT '父分类ID',
  `sort` int DEFAULT 0 COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程分类表';

-- ----------------------------
-- 课程表
-- ----------------------------
DROP TABLE IF EXISTS `train_course`;
CREATE TABLE `train_course` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `course_name` varchar(200) NOT NULL COMMENT '课程名称',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `cover_url` varchar(255) DEFAULT NULL COMMENT '封面图片',
  `description` text COMMENT '课程简介',
  `teacher_id` bigint DEFAULT NULL COMMENT '讲师ID',
  `duration` int DEFAULT 0 COMMENT '课程时长(分钟)',
  `credit` int DEFAULT 0 COMMENT '学分',
  `is_required` tinyint DEFAULT 0 COMMENT '是否必修 0否 1是',
  `status` tinyint DEFAULT 1 COMMENT '状态 0下架 1上架',
  `view_count` int DEFAULT 0 COMMENT '浏览次数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

-- ----------------------------
-- 课程章节表
-- ----------------------------
DROP TABLE IF EXISTS `train_course_chapter`;
CREATE TABLE `train_course_chapter` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `chapter_name` varchar(200) NOT NULL COMMENT '章节名称',
  `sort` int DEFAULT 0 COMMENT '排序',
  `video_url` varchar(255) DEFAULT NULL COMMENT '视频URL',
  `doc_url` varchar(255) DEFAULT NULL COMMENT '文档URL',
  `duration` int DEFAULT 0 COMMENT '时长(分钟)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_course_id` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程章节表';

-- ----------------------------
-- 学习记录表
-- ----------------------------
DROP TABLE IF EXISTS `train_learn_record`;
CREATE TABLE `train_learn_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `chapter_id` bigint DEFAULT NULL COMMENT '当前章节ID',
  `progress` int DEFAULT 0 COMMENT '进度百分比',
  `learn_time` int DEFAULT 0 COMMENT '学习时长(分钟)',
  `is_completed` tinyint DEFAULT 0 COMMENT '是否完成',
  `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_course` (`user_id`, `course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习记录表';

-- ----------------------------
-- 试卷表
-- ----------------------------
DROP TABLE IF EXISTS `train_exam_paper`;
CREATE TABLE `train_exam_paper` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `paper_name` varchar(200) NOT NULL COMMENT '试卷名称',
  `course_id` bigint DEFAULT NULL COMMENT '关联课程ID',
  `total_score` int DEFAULT 100 COMMENT '总分',
  `pass_score` int DEFAULT 60 COMMENT '及格分',
  `duration` int DEFAULT 60 COMMENT '考试时长(分钟)',
  `question_count` int DEFAULT 0 COMMENT '题目数量',
  `exam_type` varchar(20) DEFAULT 'exam' COMMENT '类型 exam考试 practice练习',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷表';

-- ----------------------------
-- 题目表
-- ----------------------------
DROP TABLE IF EXISTS `train_question`;
CREATE TABLE `train_question` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `question_type` varchar(20) NOT NULL COMMENT '题型 single单选 multi多选 judge判断 fill填空 essay简答',
  `content` text NOT NULL COMMENT '题目内容',
  `options` json DEFAULT NULL COMMENT '选项(JSON格式)',
  `answer` text COMMENT '答案',
  `analysis` text COMMENT '解析',
  `score` int DEFAULT 5 COMMENT '分值',
  `difficulty` tinyint DEFAULT 1 COMMENT '难度 1简单 2中等 3困难',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目表';

-- ----------------------------
-- 试卷题目关联表
-- ----------------------------
DROP TABLE IF EXISTS `train_paper_question`;
CREATE TABLE `train_paper_question` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `paper_id` bigint NOT NULL COMMENT '试卷ID',
  `question_id` bigint NOT NULL COMMENT '题目ID',
  `sort` int DEFAULT 0 COMMENT '排序',
  `score` int DEFAULT NULL COMMENT '分值(覆盖题目默认分值)',
  PRIMARY KEY (`id`),
  KEY `idx_paper_id` (`paper_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷题目关联表';

-- ----------------------------
-- 考试记录表
-- ----------------------------
DROP TABLE IF EXISTS `train_exam_record`;
CREATE TABLE `train_exam_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `paper_id` bigint NOT NULL COMMENT '试卷ID',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `submit_time` datetime DEFAULT NULL COMMENT '提交时间',
  `score` int DEFAULT NULL COMMENT '得分',
  `is_pass` tinyint DEFAULT NULL COMMENT '是否及格',
  `status` varchar(20) DEFAULT 'doing' COMMENT '状态 doing进行中 submitted已提交 graded已阅卷',
  `answers` json DEFAULT NULL COMMENT '答案(JSON格式)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_paper` (`user_id`, `paper_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试记录表';

-- ============================================
-- 初始数据
-- ============================================

-- 初始化部门
INSERT INTO `sys_dept` (`id`, `dept_name`, `parent_id`, `sort`, `leader`) VALUES
(1, '总公司', 0, 1, '张总'),
(2, '人力资源部', 1, 1, '李经理'),
(3, '行政部', 1, 2, '王经理'),
(4, '技术部', 1, 3, '赵经理'),
(5, '市场部', 1, 4, '刘经理'),
(6, '财务部', 1, 5, '陈经理');

-- 初始化角色
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `description`) VALUES
(1, '超级管理员', 'admin', '拥有所有权限'),
(2, '人事专员', 'hr', '人力资源管理权限'),
(3, '行政专员', 'admin_staff', '行政管理权限'),
(4, '部门经理', 'manager', '部门管理权限'),
(5, '普通员工', 'employee', '基本权限');

-- 初始化用户 (密码: 123456 -> BCrypt加密)
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `dept_id`, `role_id`, `status`) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统管理员', 1, 1, 1),
(2, 'hr001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '人事专员', 2, 2, 1),
(3, 'user', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '普通用户', 4, 5, 1);

-- 初始化菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(1, '首页', 0, '/dashboard', 'Dashboard', 'HomeFilled', 1, 'C', NULL),
(2, '基本信息', 0, '/basic', NULL, 'Document', 2, 'M', NULL),
(21, '项目管理', 2, '/basic/project', 'basic/Project', 'Folder', 1, 'C', 'basic:project:list'),
(3, '人力系统', 0, '/hr', NULL, 'User', 3, 'M', NULL),
(31, '花名册', 3, '/hr/employee', 'hr/Employee', 'Avatar', 1, 'C', 'hr:employee:list'),
(36, '招聘管理', 3, '/hr/recruit', 'hr/Recruit', 'Promotion', 2, 'C', 'hr:recruit:list'),
(32, '流程管理', 3, '/hr/workflow', 'hr/Workflow', 'Operation', 3, 'C', 'hr:workflow:list'),
(35, '履职考核', 3, '/hr/performance', 'hr/Performance', 'Medal', 4, 'C', 'hr:performance:list'),
(4, '行政系统', 0, '/admin', NULL, 'OfficeBuilding', 4, 'M', NULL),
(33, '考勤日历', 4, '/hr/attendance', 'hr/Attendance', 'Calendar', 1, 'C', 'hr:attendance:list'),
(34, '考勤排班', 4, '/hr/schedule', 'hr/Schedule', 'Clock', 2, 'C', 'hr:schedule:list'),
(41, '假勤管理', 4, '/admin/leave', 'admin/Leave', 'Tickets', 3, 'C', 'admin:leave:list'),
(42, '仓库管理', 4, '/admin/warehouse', 'admin/Warehouse', 'Box', 4, 'C', 'admin:warehouse:list'),
(43, '证照管理', 4, '/admin/certificate', 'admin/Certificate', 'Stamp', 5, 'C', 'admin:certificate:list'),
(44, '管培生', 4, '/admin/trainee', 'admin/Trainee', 'GraduationCap', 6, 'C', 'admin:trainee:list'),
(5, '考试培训', 0, '/train', NULL, 'Reading', 5, 'M', NULL),
(51, '学习平台', 5, '/train/course', 'train/Course', 'VideoPlay', 1, 'C', 'train:course:list'),
(52, '在线考试', 5, '/train/exam', 'train/Exam', 'EditPen', 2, 'C', 'train:exam:list'),
(6, '系统管理', 0, '/system', NULL, 'Setting', 6, 'M', NULL),
(61, '用户管理', 6, '/system/user', 'system/User', 'User', 1, 'C', 'system:user:list'),
(62, '角色管理', 6, '/system/role', 'system/Role', 'UserFilled', 2, 'C', 'system:role:list'),
(63, '部门管理', 6, '/system/dept', 'system/Dept', 'Share', 3, 'C', 'system:dept:list'),
(64, '菜单管理', 6, '/system/menu', 'system/Menu', 'Menu', 4, 'C', 'system:menu:list'),
(65, '岗位管理', 6, '/system/position', 'system/Position', 'Coordinate', 5, 'C', 'system:position:list');

-- 用户管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(611, '用户新增', 61, '', NULL, NULL, 1, 'F', 'system:user:add'),
(612, '用户编辑', 61, '', NULL, NULL, 2, 'F', 'system:user:edit'),
(613, '用户删除', 61, '', NULL, NULL, 3, 'F', 'system:user:delete');

-- 角色管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(621, '角色新增', 62, '', NULL, NULL, 1, 'F', 'system:role:add'),
(622, '角色编辑', 62, '', NULL, NULL, 2, 'F', 'system:role:edit'),
(623, '角色删除', 62, '', NULL, NULL, 3, 'F', 'system:role:delete'),
(624, '角色权限', 62, '', NULL, NULL, 4, 'F', 'system:role:permission');

-- 部门管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(631, '部门新增', 63, '', NULL, NULL, 1, 'F', 'system:dept:add'),
(632, '部门编辑', 63, '', NULL, NULL, 2, 'F', 'system:dept:edit'),
(633, '部门删除', 63, '', NULL, NULL, 3, 'F', 'system:dept:delete');

-- 菜单管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(641, '菜单新增', 64, '', NULL, NULL, 1, 'F', 'system:menu:add'),
(642, '菜单编辑', 64, '', NULL, NULL, 2, 'F', 'system:menu:edit'),
(643, '菜单删除', 64, '', NULL, NULL, 3, 'F', 'system:menu:delete');

-- 初始化班次
INSERT INTO `hr_shift` (`id`, `shift_name`, `shift_code`, `start_time`, `end_time`, `late_minutes`, `work_hours`) VALUES
(1, '标准班', 'STANDARD', '09:00:00', '18:00:00', 15, 8.00),
(2, '早班', 'MORNING', '07:00:00', '15:00:00', 10, 8.00),
(3, '晚班', 'EVENING', '15:00:00', '23:00:00', 10, 8.00);

-- 初始化流程定义
INSERT INTO `hr_workflow_def` (`id`, `workflow_name`, `workflow_type`, `description`) VALUES
(1, '入职流程', 'entry', '新员工入职审批流程'),
(2, '离职流程', 'leave', '员工离职审批流程'),
(3, '转正流程', 'regular', '试用期转正审批流程'),
(4, '调岗流程', 'transfer', '员工调岗审批流程');

-- 招聘管理菜单已在上方初始化

-- 初始化仓库物资分类
INSERT INTO `admin_warehouse_category` (`id`, `category_name`, `parent_id`, `sort`) VALUES
(1, '办公用品', 0, 1),
(2, '电子设备', 0, 2),
(3, '清洁用品', 0, 3),
(4, '文具', 1, 1),
(5, '纸张', 1, 2);

-- 初始化课程分类
INSERT INTO `train_course_category` (`id`, `category_name`, `parent_id`, `sort`) VALUES
(1, '入职培训', 0, 1),
(2, '专业技能', 0, 2),
(3, '管理能力', 0, 3),
(4, '企业文化', 0, 4);

-- 初始化角色菜单关联 (管理员拥有所有菜单和按钮权限)
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1, 1), (1, 2), (1, 21), (1, 3), (1, 31), (1, 32), (1, 33), (1, 34), (1, 35),
(1, 4), (1, 41), (1, 42), (1, 43), (1, 44), (1, 5), (1, 51), (1, 52),
(1, 6), (1, 61), (1, 62), (1, 63), (1, 64), (1, 65),
(1, 611), (1, 612), (1, 613),
(1, 621), (1, 622), (1, 623), (1, 624),
(1, 631), (1, 632), (1, 633),
(1, 641), (1, 642), (1, 643);

-- HR角色菜单 (人力系统全部权限，无系统管理权限)
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(2, 1), (2, 3), (2, 31), (2, 32), (2, 33), (2, 34), (2, 35);

-- 普通员工角色菜单 (只能查看基本功能)
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(5, 1), (5, 3), (5, 31), (5, 33);

-- 初始化示例岗位数据
INSERT INTO `sys_position` (`id`, `position_name`, `position_code`, `dept_id`, `position_level`, `status`) VALUES
(1, '总经理', 'GM', 1, '高层', 1),
(2, '副总经理', 'DGM', 1, '高层', 1),
(3, '人力资源总监', 'HRD', 2, '中层', 1),
(4, 'HR专员', 'HR', 2, '基层', 1),
(5, '技术总监', 'CTO', 4, '中层', 1),
(6, '高级工程师', 'SE', 4, '基层', 1),
(7, '工程师', 'DEV', 4, '基层', 1),
(8, '财务经理', 'FM', 3, '中层', 1),
(9, '会计', 'ACC', 3, '基层', 1);

-- 初始化示例员工数据
INSERT INTO `hr_employee` (`emp_no`, `name`, `gender`, `phone`, `dept_id`, `position`, `entry_date`, `status`) VALUES
('EMP001', '张三', 'M', '13800138001', 4, '高级工程师', '2022-03-15', 'active'),
('EMP002', '李四', 'M', '13800138002', 4, '工程师', '2023-01-10', 'active'),
('EMP003', '王五', 'F', '13800138003', 2, 'HR专员', '2023-06-01', 'active');

-- 初始化示例课程
INSERT INTO `train_course` (`course_name`, `category_id`, `description`, `duration`, `credit`, `is_required`, `status`) VALUES
('新员工入职培训', 1, '公司文化、规章制度、办公系统使用等', 120, 5, 1, 1),
('Java开发基础', 2, 'Java语言基础、面向对象编程', 480, 10, 0, 1),
('项目管理实践', 3, 'PMP项目管理知识体系', 360, 8, 0, 1);

-- ----------------------------
-- 应聘登记表（扫码填写）
-- ----------------------------
DROP TABLE IF EXISTS `hr_application_form`;
CREATE TABLE `hr_application_form` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint DEFAULT NULL COMMENT '关联候选人ID',
  `apply_position` varchar(100) DEFAULT NULL COMMENT '应聘职位',
  `name` varchar(50) DEFAULT NULL COMMENT '姓名',
  `gender` varchar(10) DEFAULT NULL COMMENT '性别',
  `birth_date` varchar(20) DEFAULT NULL COMMENT '出生年月',
  `marital_status` varchar(20) DEFAULT NULL COMMENT '婚姻状况',
  `ethnicity` varchar(20) DEFAULT NULL COMMENT '民族',
  `education` varchar(50) DEFAULT NULL COMMENT '最高学历',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `height` varchar(20) DEFAULT NULL COMMENT '身高(cm)',
  `weight` varchar(20) DEFAULT NULL COMMENT '体重(kg)',
  `political_status` varchar(20) DEFAULT NULL COMMENT '政治面貌',
  `native_place` varchar(100) DEFAULT NULL COMMENT '籍贯',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号码',
  `domicile` varchar(200) DEFAULT NULL COMMENT '户口所在地',
  `current_address` varchar(200) DEFAULT NULL COMMENT '现住地址',
  `emergency_contact` varchar(50) DEFAULT NULL COMMENT '紧急联系人',
  `emergency_relation` varchar(20) DEFAULT NULL COMMENT '与联系人关系',
  `emergency_phone` varchar(20) DEFAULT NULL COMMENT '紧急联系人联系方式',
  `education_history` text COMMENT '教育经历(JSON)',
  `work_history` text COMMENT '工作经历(JSON)',
  `family_members` text COMMENT '家庭关系(JSON)',
  `foreign_language` varchar(20) DEFAULT NULL COMMENT '外语水平',
  `computer_skills` varchar(100) DEFAULT NULL COMMENT '电脑软件技能',
  `has_relative_in_company` varchar(10) DEFAULT NULL COMMENT '是否有亲属在公司任职',
  `relative_name` varchar(50) DEFAULT NULL COMMENT '亲属姓名',
  `relative_position` varchar(50) DEFAULT NULL COMMENT '亲属任职',
  `has_infectious_disease` varchar(10) DEFAULT NULL COMMENT '是否有传染病',
  `has_major_illness` varchar(10) DEFAULT NULL COMMENT '最近两年是否有重大疾病',
  `can_overtime` varchar(10) DEFAULT NULL COMMENT '能否接受加班',
  `can_business_trip` varchar(10) DEFAULT NULL COMMENT '能否接受出差',
  `can_relocate` varchar(10) DEFAULT NULL COMMENT '能否接受调岗',
  `expected_salary` varchar(50) DEFAULT NULL COMMENT '期望薪资',
  `expected_start_date` varchar(50) DEFAULT NULL COMMENT '预计到岗时间',
  `signature` longtext COMMENT '签名(base64图片)',
  `sign_date` varchar(20) DEFAULT NULL COMMENT '签名日期',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待处理 processed已处理',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应聘登记表';

-- ----------------------------
-- 模板管理表
-- ----------------------------
DROP TABLE IF EXISTS `hr_template`;
CREATE TABLE `hr_template` (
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

SET FOREIGN_KEY_CHECKS = 1;
