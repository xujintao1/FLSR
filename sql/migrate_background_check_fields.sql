-- 添加背景调查相关字段
ALTER TABLE `hr_background_check` 
ADD COLUMN `education_check` text COMMENT '教育背景调查' AFTER `result`,
ADD COLUMN `business_level` text COMMENT '业务水平' AFTER `education_check`,
ADD COLUMN `teamwork` text COMMENT '团队合作' AFTER `business_level`,
ADD COLUMN `personality` text COMMENT '性格特点' AFTER `teamwork`,
ADD COLUMN `violations` text COMMENT '违纪违规' AFTER `personality`,
ADD COLUMN `contacts` text COMMENT '联系人信息JSON' AFTER `violations`,
ADD COLUMN `interview_records` text COMMENT '访谈记录JSON' AFTER `contacts`;
