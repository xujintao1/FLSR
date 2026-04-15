-- 餐厅管理表
CREATE TABLE IF NOT EXISTS admin_canteen (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    canteen_name VARCHAR(100) COMMENT '餐厅名称',
    location VARCHAR(200) COMMENT '位置',
    contact_person VARCHAR(50) COMMENT '联系人',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    capacity INT COMMENT '容纳人数',
    business_hours VARCHAR(50) COMMENT '营业时间',
    meal_price DECIMAL(10,2) COMMENT '餐标(元)',
    meal_type VARCHAR(20) COMMENT '餐类(早餐/午餐/晚餐/全天)',
    status VARCHAR(20) DEFAULT '正常' COMMENT '状态(正常/停用/合同到期)',
    contract_no VARCHAR(50) COMMENT '合同编号',
    contract_start_date DATE COMMENT '合同开始日期',
    contract_end_date DATE COMMENT '合同结束日期',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '餐厅管理';

-- 车辆管理表
CREATE TABLE IF NOT EXISTS admin_vehicle (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plate_number VARCHAR(20) COMMENT '车牌号',
    vehicle_type VARCHAR(20) COMMENT '车辆类型(轿车/SUV/商务车/货车/其他)',
    brand VARCHAR(50) COMMENT '品牌',
    model VARCHAR(50) COMMENT '型号',
    color VARCHAR(20) COMMENT '颜色',
    seats INT COMMENT '座位数',
    engine_no VARCHAR(50) COMMENT '发动机号',
    vin VARCHAR(50) COMMENT '车架号',
    purchase_date DATE COMMENT '购买日期',
    purchase_price DECIMAL(12,2) COMMENT '购买价格',
    use_dept VARCHAR(100) COMMENT '使用部门',
    driver VARCHAR(50) COMMENT '驾驶员',
    driver_phone VARCHAR(20) COMMENT '驾驶员电话',
    insurance_expire_date DATE COMMENT '保险到期日',
    inspection_expire_date DATE COMMENT '年检到期日',
    mileage INT COMMENT '里程数(km)',
    status VARCHAR(20) DEFAULT '在用' COMMENT '状态(在用/维修中/闲置/报废)',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '车辆管理';

-- 添加菜单(如果尚未添加)
INSERT INTO sys_menu (menu_name, parent_id, path, component, icon, sort, menu_type, visible) 
SELECT '餐厅管理', 4, '/admin/canteen', 'admin/Canteen', 'Food', 4, 'C', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = '/admin/canteen');

INSERT INTO sys_menu (menu_name, parent_id, path, component, icon, sort, menu_type, visible) 
SELECT '车辆管理', 4, '/admin/vehicle', 'admin/Vehicle', 'Van', 5, 'C', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = '/admin/vehicle');
