-- 印章管理模块数据库初始化

-- 1. 印章表
CREATE TABLE IF NOT EXISTS `seal_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `seal_name` varchar(100) NOT NULL COMMENT '印章名称',
  `seal_type` varchar(50) DEFAULT NULL COMMENT '印章类型（公章、财务章、合同章等）',
  `company` varchar(200) DEFAULT NULL COMMENT '所属公司',
  `keeper` varchar(50) DEFAULT NULL COMMENT '保管人',
  `keeper_phone` varchar(20) DEFAULT NULL COMMENT '保管人电话',
  `location` varchar(200) DEFAULT NULL COMMENT '存放位置',
  `status` tinyint DEFAULT 1 COMMENT '状态（1-正常 0-停用）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='印章信息表';

-- 2. 用印申请表
CREATE TABLE IF NOT EXISTS `seal_application` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `application_no` varchar(50) NOT NULL COMMENT '申请编号',
  `seal_id` bigint NOT NULL COMMENT '印章ID',
  `applicant_id` bigint NOT NULL COMMENT '申请人ID',
  `applicant_name` varchar(50) NOT NULL COMMENT '申请人姓名',
  `dept_name` varchar(100) DEFAULT NULL COMMENT '申请部门',
  `apply_reason` varchar(500) NOT NULL COMMENT '申请事由',
  `document_type` varchar(100) DEFAULT NULL COMMENT '文件类型',
  `document_name` varchar(200) DEFAULT NULL COMMENT '文件名称',
  `use_count` int DEFAULT 1 COMMENT '用印份数',
  `use_date` date DEFAULT NULL COMMENT '计划用印日期',
  `status` tinyint DEFAULT 0 COMMENT '状态（0-待审批 1-审批中 2-已通过 3-已拒绝 4-已用印）',
  `oa_process_id` varchar(100) DEFAULT NULL COMMENT 'OA流程实例ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批完成时间',
  `use_time` datetime DEFAULT NULL COMMENT '实际用印时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_seal_id` (`seal_id`),
  KEY `idx_applicant_id` (`applicant_id`),
  KEY `idx_application_no` (`application_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用印申请表';

-- 3. 添加印章管理菜单（在档案管理上方）
INSERT INTO `sys_menu` (`menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `visible`, `perms`)
VALUES ('印章管理', 4, '/admin/seal', 'admin/Seal', 'Stamp', 5, 'C', 1, 'admin:seal:list');

-- 获取新插入的菜单ID
SET @seal_menu_id = LAST_INSERT_ID();

-- 4. 为角色分配菜单权限
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1, @seal_menu_id);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2, @seal_menu_id);
