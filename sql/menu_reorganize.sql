-- 菜单调整脚本
-- 1. 在人力系统(id=3)下添加考勤管理节点
INSERT INTO sys_menu (menu_name, parent_id, path, component, icon, sort, menu_type, visible) 
VALUES ('考勤管理', 3, '/hr/attendance-mgmt', NULL, 'Calendar', 5, 'M', 1);

SET @attendance_mgmt_id = LAST_INSERT_ID();

-- 2. 将考勤相关菜单从行政系统移至考勤管理
-- 考勤日历 (id=33)
UPDATE sys_menu SET parent_id = @attendance_mgmt_id, sort = 1 WHERE id = 33;
-- 考勤排班 (id=34)
UPDATE sys_menu SET parent_id = @attendance_mgmt_id, sort = 2 WHERE id = 34;
-- 假勤管理 (id=41)
UPDATE sys_menu SET parent_id = @attendance_mgmt_id, sort = 3 WHERE id = 41;

-- 3. 将人力系统下的"流程管理"改名为"人事管理"
UPDATE sys_menu SET menu_name = '人事管理' WHERE id = 32;

-- 4. 调整行政系统下菜单
-- 将"仓库管理"改名为"固定资产"
UPDATE sys_menu SET menu_name = '固定资产', sort = 2 WHERE id = 42;
-- 证照管理排序
UPDATE sys_menu SET sort = 3 WHERE id = 43;
-- 将"管培生"改名为"档案管理"并调整排序
UPDATE sys_menu SET menu_name = '档案管理', sort = 1 WHERE id = 44;

-- 5. 添加餐厅管理和车辆管理
INSERT INTO sys_menu (menu_name, parent_id, path, component, icon, sort, menu_type, visible) 
VALUES ('餐厅管理', 4, '/admin/canteen', 'admin/Canteen', 'Food', 4, 'C', 1);

INSERT INTO sys_menu (menu_name, parent_id, path, component, icon, sort, menu_type, visible) 
VALUES ('车辆管理', 4, '/admin/vehicle', 'admin/Vehicle', 'Van', 5, 'C', 1);
