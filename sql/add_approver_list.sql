-- 添加审批人员列表字段到面试表
ALTER TABLE hr_interview ADD COLUMN approver_list TEXT COMMENT '审批人员列表（JSON格式）';
