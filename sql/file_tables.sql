-- 文件共享管理系统 - 文件相关表初始化脚本
SET NAMES utf8mb4;

-- 文件夹表
DROP TABLE IF EXISTS `file_folder`;
CREATE TABLE `file_folder` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL COMMENT '文件夹名称',
  `parent_id` bigint DEFAULT 0 COMMENT '父文件夹ID',
  `owner_id` bigint NOT NULL COMMENT '所有者ID',
  `owner_type` tinyint DEFAULT 1 COMMENT '所有者类型 1个人 2部门 3公司',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `path` varchar(1000) DEFAULT '/' COMMENT '路径',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`),
  KEY `idx_owner` (`owner_id`, `owner_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件夹表';

-- 文件信息表
DROP TABLE IF EXISTS `file_info`;
CREATE TABLE `file_info` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `file_name` varchar(255) NOT NULL COMMENT '文件名',
  `original_name` varchar(255) DEFAULT NULL COMMENT '原始文件名',
  `file_path` varchar(500) NOT NULL COMMENT '存储路径',
  `file_size` bigint DEFAULT 0 COMMENT '文件大小(字节)',
  `file_ext` varchar(50) DEFAULT NULL COMMENT '文件扩展名',
  `mime_type` varchar(100) DEFAULT NULL COMMENT 'MIME类型',
  `folder_id` bigint DEFAULT NULL COMMENT '所属文件夹ID',
  `uploader_id` bigint NOT NULL COMMENT '上传者ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `scope` tinyint DEFAULT 1 COMMENT '范围 1个人 2部门 3公司',
  `version` int DEFAULT 1 COMMENT '版本号',
  `deleted` tinyint DEFAULT 0 COMMENT '是否删除 0否 1是',
  `deleted_at` datetime DEFAULT NULL COMMENT '删除时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_folder` (`folder_id`),
  KEY `idx_uploader` (`uploader_id`),
  KEY `idx_dept` (`dept_id`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件信息表';

-- 文件版本表
DROP TABLE IF EXISTS `file_version`;
CREATE TABLE `file_version` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `file_id` bigint NOT NULL COMMENT '文件ID',
  `version` int NOT NULL COMMENT '版本号',
  `file_path` varchar(500) NOT NULL COMMENT '存储路径',
  `file_size` bigint DEFAULT 0 COMMENT '文件大小',
  `uploader_id` bigint NOT NULL COMMENT '上传者ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_file` (`file_id`),
  KEY `idx_version` (`file_id`, `version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件版本表';

-- 文件权限表
DROP TABLE IF EXISTS `file_permission`;
CREATE TABLE `file_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `target_type` tinyint NOT NULL COMMENT '目标类型 1文件 2文件夹',
  `target_id` bigint NOT NULL COMMENT '目标ID',
  `grantee_type` tinyint NOT NULL COMMENT '授权对象类型 1用户 2部门 3全员',
  `grantee_id` bigint DEFAULT NULL COMMENT '授权对象ID',
  `can_view` tinyint DEFAULT 1 COMMENT '查看权限',
  `can_download` tinyint DEFAULT 0 COMMENT '下载权限',
  `can_edit` tinyint DEFAULT 0 COMMENT '编辑权限',
  `can_delete` tinyint DEFAULT 0 COMMENT '删除权限',
  `can_share` tinyint DEFAULT 0 COMMENT '分享权限',
  `can_grant` tinyint DEFAULT 0 COMMENT '再授权权限',
  `grantor_id` bigint NOT NULL COMMENT '授权者ID',
  `expire_at` datetime DEFAULT NULL COMMENT '过期时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`),
  KEY `idx_grantee` (`grantee_type`, `grantee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件权限表';

-- 文件分享表
DROP TABLE IF EXISTS `file_share`;
CREATE TABLE `file_share` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `file_id` bigint NOT NULL COMMENT '文件ID',
  `share_token` varchar(64) NOT NULL COMMENT '分享令牌',
  `password` varchar(20) DEFAULT NULL COMMENT '访问密码',
  `expire_at` datetime DEFAULT NULL COMMENT '过期时间',
  `max_views` int DEFAULT NULL COMMENT '最大访问次数',
  `view_count` int DEFAULT 0 COMMENT '已访问次数',
  `creator_id` bigint NOT NULL COMMENT '创建者ID',
  `status` tinyint DEFAULT 1 COMMENT '状态 0禁用 1启用',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token` (`share_token`),
  KEY `idx_file` (`file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件分享表';

-- 文件收藏表
DROP TABLE IF EXISTS `file_favorite`;
CREATE TABLE `file_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `file_id` bigint NOT NULL COMMENT '文件ID',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_file` (`user_id`, `file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件收藏表';

-- 文件访问记录表
DROP TABLE IF EXISTS `file_access_log`;
CREATE TABLE `file_access_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `file_id` bigint NOT NULL COMMENT '文件ID',
  `action` varchar(50) NOT NULL COMMENT '操作类型',
  `ip` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_file` (`file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件访问记录表';

-- 文件审计日志表
DROP TABLE IF EXISTS `file_audit_log`;
CREATE TABLE `file_audit_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '操作用户ID',
  `user_name` varchar(50) DEFAULT NULL COMMENT '用户名',
  `action` varchar(50) NOT NULL COMMENT '操作类型',
  `target_type` tinyint NOT NULL COMMENT '目标类型 1文件 2文件夹',
  `target_id` bigint NOT NULL COMMENT '目标ID',
  `target_name` varchar(255) DEFAULT NULL COMMENT '目标名称',
  `detail` text COMMENT '详细信息',
  `ip` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_target` (`target_type`, `target_id`),
  KEY `idx_time` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件审计日志表';
