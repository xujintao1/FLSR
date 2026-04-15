CREATE TABLE IF NOT EXISTS admin_fixed_asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_category VARCHAR(50),
    asset_no VARCHAR(50),
    asset_name VARCHAR(100),
    asset_model VARCHAR(100),
    unit VARCHAR(20),
    asset_quantity INT DEFAULT 0,
    actual_quantity INT DEFAULT 0,
    use_dept VARCHAR(100),
    location VARCHAR(200),
    user_name VARCHAR(50),
    user_signature VARCHAR(255),
    remark VARCHAR(500),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
