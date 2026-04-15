-- 档案管理表
CREATE TABLE IF NOT EXISTS admin_archive (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    security_level VARCHAR(20) COMMENT '密级',
    volume_no VARCHAR(50) COMMENT '卷号',
    serial_no VARCHAR(50) COMMENT '序号',
    archive_no VARCHAR(50) COMMENT '编号',
    title VARCHAR(200) COMMENT '题名',
    responsible VARCHAR(100) COMMENT '责任者',
    archive_name VARCHAR(200) COMMENT '档案名称',
    archive_type VARCHAR(50) COMMENT '档案类型',
    department VARCHAR(100) COMMENT '所属部门',
    keeper VARCHAR(50) COMMENT '保管人',
    location VARCHAR(200) COMMENT '存放位置',
    status VARCHAR(20) DEFAULT '正常' COMMENT '状态：正常、借出、销毁',
    archive_date DATETIME COMMENT '归档日期',
    expiry_date DATETIME COMMENT '到期日期',
    page_count INT COMMENT '页数',
    file_url VARCHAR(500) COMMENT '附件路径',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='档案管理';

-- 添加档案管理菜单（parent_id=4 是行政系统菜单）
INSERT INTO sys_menu (id, parent_id, menu_name, path, icon, sort, create_time) VALUES
(260, 4, '档案管理', '/admin/archive', 'Folder', 60, NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), path = VALUES(path);
