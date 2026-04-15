-- 修复乱码菜单脚本
-- 问题：某些财务系统菜单被错误导入人力系统，且中文名称显示为乱码

SET NAMES utf8mb4;

-- 1. 首先查看当前所有菜单（用于诊断）
-- SELECT id, menu_name, path, parent_id FROM sys_menu ORDER BY id;

-- 2. 删除不属于人力系统的财务相关菜单（这些菜单对应的API在人力系统中不存在）
-- 根据path特征识别财务菜单
DELETE FROM sys_menu WHERE path LIKE '%/finance/%';
DELETE FROM sys_menu WHERE path LIKE '%bank-interest%';
DELETE FROM sys_menu WHERE path LIKE '%account-transfer%';
DELETE FROM sys_menu WHERE path LIKE '%family-visit%';

-- 3. 删除menu_name为乱码的菜单（乱码特征：包含Ã¥、Ã¦、Ã§、Ã¨、Ã©等）
DELETE FROM sys_menu WHERE menu_name REGEXP '[Ã]';

-- 4. 同时清理角色菜单关联表中的无效记录
DELETE FROM sys_role_menu WHERE menu_id NOT IN (SELECT id FROM sys_menu);

-- 5. 验证修复结果
SELECT id, menu_name, path, parent_id, menu_type FROM sys_menu ORDER BY parent_id, sort;
