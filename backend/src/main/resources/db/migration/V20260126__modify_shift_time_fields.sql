-- 班次表字段修改：将2个时间字段改为4个（上午上班/下班，下午上班/下班）
-- 执行时间：2026-01-26

-- 检查是否需要迁移（如果 start_time 字段存在则执行迁移）
-- 如果已经有 start_time1 字段则跳过

-- 添加新字段（如果不存在）
ALTER TABLE hr_shift 
ADD COLUMN IF NOT EXISTS start_time1 TIME COMMENT '上午上班时间',
ADD COLUMN IF NOT EXISTS end_time1 TIME COMMENT '上午下班时间',
ADD COLUMN IF NOT EXISTS start_time2 TIME COMMENT '下午上班时间',
ADD COLUMN IF NOT EXISTS end_time2 TIME COMMENT '下午下班时间';

-- 如果旧字段存在，迁移数据
-- UPDATE hr_shift SET start_time1 = start_time, end_time2 = end_time WHERE start_time IS NOT NULL;

-- 删除旧字段（可选，建议手动确认后执行）
-- ALTER TABLE hr_shift DROP COLUMN IF EXISTS start_time;
-- ALTER TABLE hr_shift DROP COLUMN IF EXISTS end_time;
