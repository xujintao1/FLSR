-- 添加满意度调查关联OA流程标识字段
ALTER TABLE satisfaction_survey ADD COLUMN oa_process_key VARCHAR(100) DEFAULT NULL COMMENT '关联的OA流程标识';

-- 更新现有的"员工满意度"调查，关联到OA流程
UPDATE satisfaction_survey 
SET oa_process_key = 'PROC-N7Z1J6915670RZYT1RWMZNJ8CSQUZB' 
WHERE title LIKE '%满意度%' AND oa_process_key IS NULL;
