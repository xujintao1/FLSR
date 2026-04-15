-- 入职流程扩展字段迁移
-- 添加到 hr_candidate 表

-- 日期相关字段
ALTER TABLE hr_candidate ADD COLUMN contract_start_date DATE COMMENT '合同开始日期';
ALTER TABLE hr_candidate ADD COLUMN probation_start_date DATE COMMENT '试用期开始日期';

-- 入职流程扩展字段
ALTER TABLE hr_candidate ADD COLUMN staff_type VARCHAR(50) COMMENT '人员类型 (staff/manager)';
ALTER TABLE hr_candidate ADD COLUMN sign_date DATE COMMENT '签署日期';
ALTER TABLE hr_candidate ADD COLUMN contract_type VARCHAR(50) COMMENT '合同类型 (fixed/flexible)';
ALTER TABLE hr_candidate ADD COLUMN contract_duration INT COMMENT '合同期限（年）';
ALTER TABLE hr_candidate ADD COLUMN probation_duration INT COMMENT '试用期（月）';
ALTER TABLE hr_candidate ADD COLUMN social_insurance VARCHAR(50) COMMENT '社保缴纳方式';
ALTER TABLE hr_candidate ADD COLUMN salary_level VARCHAR(100) COMMENT '薪酬级别';
ALTER TABLE hr_candidate ADD COLUMN address VARCHAR(500) COMMENT '乙方通讯地址';
ALTER TABLE hr_candidate ADD COLUMN id_card_address VARCHAR(500) COMMENT '身份证地址';
ALTER TABLE hr_candidate ADD COLUMN work_task TEXT COMMENT '工作任务';
ALTER TABLE hr_candidate ADD COLUMN position_id BIGINT COMMENT '岗位ID';
ALTER TABLE hr_candidate ADD COLUMN entry_attachments TEXT COMMENT '入职附件JSON';
ALTER TABLE hr_candidate ADD COLUMN oa_instance_id VARCHAR(100) COMMENT 'OA流程实例ID（UUID格式）';
ALTER TABLE hr_candidate ADD COLUMN oa_approval_status VARCHAR(50) COMMENT 'OA审批状态';
