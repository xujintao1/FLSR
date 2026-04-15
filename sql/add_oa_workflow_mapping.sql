-- OA流程映射表
-- 配置人力系统流程类型与OA系统流程标识的对应关系

CREATE TABLE IF NOT EXISTS hr_oa_workflow_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    hr_workflow_type VARCHAR(50) NOT NULL COMMENT '人力系统流程类型（如：entry, resign, regular）',
    hr_workflow_name VARCHAR(100) NOT NULL COMMENT '人力系统流程名称',
    oa_process_key VARCHAR(100) NOT NULL COMMENT 'OA系统流程标识',
    oa_process_name VARCHAR(100) COMMENT 'OA系统流程名称',
    field_mapping TEXT COMMENT '字段映射JSON（人力字段->OA字段）',
    status INT DEFAULT 1 COMMENT '状态：0禁用 1启用',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_hr_workflow_type (hr_workflow_type)
) COMMENT 'OA流程映射配置表';

-- 插入默认映射配置（请根据OA系统实际流程标识修改）
INSERT INTO hr_oa_workflow_mapping (hr_workflow_type, hr_workflow_name, oa_process_key, oa_process_name, field_mapping, remark) VALUES
('entry', '入职审批', 'employee_entry', '员工入职', 
 '{"candidateName":"employeeName","employeeNo":"employeeNo","deptName":"departmentName","entryDate":"entryDate","position":"position","contractNo":"contractNo"}',
 '新员工入职办理流程'),
('resign', '离职审批', 'employee_resign', '员工离职',
 '{"employeeName":"employeeName","employeeNo":"employeeNo","deptName":"departmentName","resignDate":"resignDate","resignReason":"resignReason"}',
 '员工离职申请流程'),
('regular', '转正审批', 'employee_regular', '员工转正',
 '{"employeeName":"employeeName","employeeNo":"employeeNo","deptName":"departmentName","regularDate":"regularDate","workSummary":"workSummary"}',
 '试用期转正流程'),
('leave', '请假审批', 'employee_leave', '员工请假',
 '{"employeeName":"employeeName","employeeNo":"employeeNo","deptName":"departmentName","leaveType":"leaveType","startTime":"startTime","endTime":"endTime","leaveDays":"leaveDays","leaveReason":"leaveReason"}',
 '员工请假申请流程'),
('transfer', '调岗审批', 'employee_transfer', '员工调岗',
 '{"employeeName":"employeeName","employeeNo":"employeeNo","fromDept":"fromDept","toDept":"toDept","fromPosition":"fromPosition","toPosition":"toPosition","effectDate":"effectDate","transferReason":"transferReason"}',
 '员工调动/调岗流程')
ON DUPLICATE KEY UPDATE
    oa_process_key = VALUES(oa_process_key),
    oa_process_name = VALUES(oa_process_name),
    field_mapping = VALUES(field_mapping);

-- 查看映射配置
SELECT * FROM hr_oa_workflow_mapping;
