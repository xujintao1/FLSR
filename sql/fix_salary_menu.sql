-- 删除侧边栏中的薪酬福利菜单
SET NAMES utf8mb4;

-- 先查看当前薪酬福利菜单
-- SELECT * FROM sys_menu WHERE menu_name = '薪酬福利';

-- 删除薪酬福利菜单
DELETE FROM sys_menu WHERE menu_name = '薪酬福利' AND path = '/hr/salary';
