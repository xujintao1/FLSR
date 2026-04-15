-- 添加满意度调查流程映射
INSERT INTO hr_oa_workflow_mapping (hr_workflow_type, hr_workflow_name, oa_process_key, oa_process_name, status, create_time, update_time)
SELECT 'satisfaction', '满意度调查', 'PROC-N7Z1J6915670RZYT1RWMZNJ8CSQUZB', '员工满意度调查', 1, NOW(), NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM hr_oa_workflow_mapping WHERE hr_workflow_type = 'satisfaction');
