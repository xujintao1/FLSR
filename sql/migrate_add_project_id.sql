-- 添加 project_id 字段到候选人表
ALTER TABLE `hr_candidate` ADD COLUMN `project_id` bigint DEFAULT NULL COMMENT '项目ID（用户选择的项目）' AFTER `apply_dept_id`;
