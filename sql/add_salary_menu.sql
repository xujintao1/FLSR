-- 薪酬福利和培训管理菜单调整
SET NAMES utf8mb4;

-- 1. 在人力系统(id=3)下添加薪酬福利菜单
INSERT INTO sys_menu (id, menu_name, parent_id, path, component, icon, sort, menu_type, visible, perms) 
VALUES (37, '薪酬福利', 3, '/hr/salary', 'hr/Salary', 'Money', 5, 'C', 1, 'hr:salary:list');

-- 2. 将管培生(id=44)移动到考试培训(id=5)下，并改名为培训管理
UPDATE sys_menu SET parent_id = 5, menu_name = '培训管理', path = '/train/trainee', component = 'train/Trainee', sort = 3 WHERE id = 44;

-- 3. 在hr_employee表添加薪酬字段
ALTER TABLE hr_employee ADD COLUMN base_salary decimal(10,2) DEFAULT 0 COMMENT '基本工资';
ALTER TABLE hr_employee ADD COLUMN position_salary decimal(10,2) DEFAULT 0 COMMENT '岗位工资';
ALTER TABLE hr_employee ADD COLUMN performance_salary decimal(10,2) DEFAULT 0 COMMENT '绩效工资';

-- 4. 创建薪酬福利表
CREATE TABLE IF NOT EXISTS `hr_salary` (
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

-- 5. 更新hr_performance表添加evaluator_id和deadline-- 履职考核表新增字段
ALTER TABLE hr_performance ADD COLUMN IF NOT EXISTS evaluator_id BIGINT COMMENT '评价人ID';
ALTER TABLE hr_performance ADD COLUMN IF NOT EXISTS deadline DATE COMMENT '截止日期';

-- 固定资产表
CREATE TABLE IF NOT EXISTS admin_archive (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_category VARCHAR(50) COMMENT '资产类别',
    asset_no VARCHAR(50) COMMENT '资产编号',
    asset_name VARCHAR(100) COMMENT '资产名称',
    asset_model VARCHAR(100) COMMENT '资产型号',
    unit VARCHAR(20) COMMENT '单位',
    asset_quantity INT DEFAULT 0 COMMENT '资产数量',
    actual_quantity INT DEFAULT 0 COMMENT '实盘数量',
    use_dept VARCHAR(100) COMMENT '使用部门',
    location VARCHAR(200) COMMENT '所在位置',
    user_name VARCHAR(50) COMMENT '使用人',
    user_signature VARCHAR(255) COMMENT '使用人签字',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='固定资产';
