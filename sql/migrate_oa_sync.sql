-- OA系统对接表
-- 用于记录人力系统与外部OA系统的审批流同步状态

-- OA对接配置表
CREATE TABLE IF NOT EXISTS hr_oa_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    oa_name VARCHAR(100) NOT NULL COMMENT 'OA系统名称',
    oa_code VARCHAR(50) NOT NULL UNIQUE COMMENT 'OA系统编码',
    api_url VARCHAR(500) COMMENT 'OA系统API地址',
    api_key VARCHAR(200) COMMENT 'API密钥',
    api_secret VARCHAR(200) COMMENT 'API密钥',
    callback_url VARCHAR(500) COMMENT '回调地址',
    status INT DEFAULT 1 COMMENT '状态：0禁用 1启用',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT 'OA系统对接配置表';

-- OA审批同步记录表
CREATE TABLE IF NOT EXISTS hr_oa_sync (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    instance_id BIGINT NOT NULL COMMENT '本地流程实例ID',
    oa_code VARCHAR(50) NOT NULL COMMENT 'OA系统编码',
    oa_instance_id VARCHAR(100) COMMENT 'OA系统流程实例ID',
    oa_flow_code VARCHAR(100) COMMENT 'OA流程编码',
    sync_status VARCHAR(20) DEFAULT 'pending' COMMENT '同步状态：pending待同步 synced已同步 failed失败',
    oa_status VARCHAR(20) COMMENT 'OA审批状态：pending待审批 approved已通过 rejected已拒绝',
    last_sync_time DATETIME COMMENT '最后同步时间',
    sync_message VARCHAR(500) COMMENT '同步消息/错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_instance_id (instance_id),
    INDEX idx_oa_instance_id (oa_instance_id),
    INDEX idx_oa_code (oa_code)
) COMMENT 'OA审批同步记录表';

-- OA审批节点记录表（记录OA端的审批明细）
CREATE TABLE IF NOT EXISTS hr_oa_approval_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sync_id BIGINT NOT NULL COMMENT 'OA同步记录ID',
    instance_id BIGINT NOT NULL COMMENT '本地流程实例ID',
    oa_node_id VARCHAR(100) COMMENT 'OA节点ID',
    oa_node_name VARCHAR(100) COMMENT 'OA节点名称',
    approver_id VARCHAR(100) COMMENT 'OA审批人ID',
    approver_name VARCHAR(100) COMMENT 'OA审批人姓名',
    approver_dept VARCHAR(100) COMMENT 'OA审批人部门',
    action VARCHAR(20) COMMENT '审批动作：approve/reject/transfer/return',
    comment VARCHAR(1000) COMMENT '审批意见',
    approve_time DATETIME COMMENT '审批时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_sync_id (sync_id),
    INDEX idx_instance_id (instance_id)
) COMMENT 'OA审批节点记录表';

-- 修改流程实例表，增加OA关联字段
ALTER TABLE hr_workflow_instance 
ADD COLUMN IF NOT EXISTS oa_sync_status VARCHAR(20) DEFAULT NULL COMMENT 'OA同步状态',
ADD COLUMN IF NOT EXISTS oa_approval_status VARCHAR(20) DEFAULT NULL COMMENT 'OA审批状态';

-- 插入默认OA配置（示例）
INSERT INTO hr_oa_config (oa_name, oa_code, api_url, callback_url, status, remark) VALUES
('内部OA系统', 'INTERNAL_OA', 'http://oa.example.com/api', 'http://hr.example.com/api/oa/callback', 1, '公司内部OA系统');
