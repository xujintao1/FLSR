-- 文件共享系统建表脚本
-- 文件夹/目录树
CREATE TABLE IF NOT EXISTS `file_folder` (
  `id`          BIGINT NOT NULL AUTO_INCREMENT,
  `parent_id`   BIGINT NOT NULL DEFAULT 0 COMMENT '父目录ID，0=根目录',
  `name`        VARCHAR(255) NOT NULL COMMENT '文件夹名称',
  `owner_id`    BIGINT NOT NULL COMMENT '创建者用户ID',
  `owner_name`  VARCHAR(100) COMMENT '创建者姓名',
  `owner_type`  TINYINT NOT NULL DEFAULT 1 COMMENT '1=个人 2=部门 3=公司',
  `dept_id`     BIGINT COMMENT '所属部门ID',
  `dept_name`   VARCHAR(200) COMMENT '所属部门名称',
  `level_code`  VARCHAR(500) COMMENT '层级路径，如 0/1/5/12，用于快速查子孙',
  `sort_no`     INT NOT NULL DEFAULT 0 COMMENT '排序',
  `remark`      VARCHAR(500) COMMENT '备注',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT NOT NULL DEFAULT 0 COMMENT '0=正常 1=已删除',
  PRIMARY KEY (`id`),
  INDEX `idx_parent_id` (`parent_id`),
  INDEX `idx_owner_id` (`owner_id`),
  INDEX `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件夹';

-- 文件元数据
CREATE TABLE IF NOT EXISTS `file_info` (
  `id`                BIGINT NOT NULL AUTO_INCREMENT,
  `folder_id`         BIGINT NOT NULL DEFAULT 0 COMMENT '所在文件夹ID',
  `file_name`         VARCHAR(500) NOT NULL COMMENT '文件显示名',
  `file_ext`          VARCHAR(50) COMMENT '文件扩展名，小写，如 pdf docx xlsx',
  `file_size`         BIGINT COMMENT '文件大小（字节）',
  `mime_type`         VARCHAR(200) COMMENT 'MIME类型',
  `storage_bucket`    VARCHAR(100) COMMENT 'MinIO Bucket名',
  `storage_path`      VARCHAR(1000) COMMENT 'MinIO对象路径',
  `md5`               VARCHAR(64) COMMENT '文件MD5，用于秒传判断',
  `version`           INT NOT NULL DEFAULT 1 COMMENT '当前版本号',
  `uploader_id`       BIGINT NOT NULL COMMENT '上传者用户ID',
  `uploader_name`     VARCHAR(100) COMMENT '上传者姓名',
  `dept_id`           BIGINT COMMENT '所属部门ID',
  `dept_name`         VARCHAR(200) COMMENT '所属部门名称',
  `oa_process_no`     VARCHAR(200) COMMENT 'OA流程号（来源关联）',
  `oa_process_type`   VARCHAR(100) COMMENT 'OA流程类型',
  `tag_ids`           VARCHAR(500) COMMENT '标签ID列表，JSON数组格式',
  `description`       TEXT COMMENT '文件描述',
  `download_count`    INT NOT NULL DEFAULT 0 COMMENT '下载次数',
  `view_count`        INT NOT NULL DEFAULT 0 COMMENT '预览次数',
  `status`            TINYINT NOT NULL DEFAULT 1 COMMENT '1=正常 2=回收站 3=归档',
  `created_at`        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`           TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_folder_id` (`folder_id`),
  INDEX `idx_uploader_id` (`uploader_id`),
  INDEX `idx_dept_id` (`dept_id`),
  INDEX `idx_md5` (`md5`),
  INDEX `idx_status` (`status`),
  INDEX `idx_file_ext` (`file_ext`),
  INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件信息';

-- 文件版本历史
CREATE TABLE IF NOT EXISTS `file_version` (
  `id`            BIGINT NOT NULL AUTO_INCREMENT,
  `file_id`       BIGINT NOT NULL COMMENT '文件ID',
  `version`       INT NOT NULL COMMENT '版本号',
  `file_name`     VARCHAR(500) COMMENT '版本文件名',
  `file_size`     BIGINT COMMENT '文件大小（字节）',
  `storage_bucket` VARCHAR(100),
  `storage_path`  VARCHAR(1000) COMMENT 'MinIO对象路径',
  `md5`           VARCHAR(64),
  `uploader_id`   BIGINT NOT NULL COMMENT '上传者用户ID',
  `uploader_name` VARCHAR(100) COMMENT '上传者姓名',
  `remark`        VARCHAR(500) COMMENT '版本说明',
  `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_version` (`file_id`, `version`),
  INDEX `idx_file_id` (`file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件版本历史';

-- 文件/文件夹权限（精细化权限控制）
CREATE TABLE IF NOT EXISTS `file_permission` (
  `id`            BIGINT NOT NULL AUTO_INCREMENT,
  `target_type`   TINYINT NOT NULL COMMENT '授权目标类型：1=文件 2=文件夹',
  `target_id`     BIGINT NOT NULL COMMENT '授权目标ID',
  `grantee_type`  TINYINT NOT NULL COMMENT '被授权方类型：1=用户 2=部门 3=角色 4=全员',
  `grantee_id`    BIGINT COMMENT '被授权方ID（grantee_type=4时为NULL）',
  `grantee_name`  VARCHAR(200) COMMENT '被授权方名称',
  `grantor_id`    BIGINT NOT NULL COMMENT '授权人用户ID（创建者或有can_grant权限的人）',
  `grantor_name`  VARCHAR(100) COMMENT '授权人姓名',
  `can_view`      TINYINT NOT NULL DEFAULT 0 COMMENT '是否可预览',
  `can_download`  TINYINT NOT NULL DEFAULT 0 COMMENT '是否可下载',
  `can_upload`    TINYINT NOT NULL DEFAULT 0 COMMENT '是否可上传（针对文件夹）',
  `can_edit`      TINYINT NOT NULL DEFAULT 0 COMMENT '是否可编辑/覆盖',
  `can_delete`    TINYINT NOT NULL DEFAULT 0 COMMENT '是否可删除',
  `can_share`     TINYINT NOT NULL DEFAULT 0 COMMENT '是否可分享给他人',
  `can_grant`     TINYINT NOT NULL DEFAULT 0 COMMENT '是否可再次授权给他人（委托授权）',
  `inherit`       TINYINT NOT NULL DEFAULT 1 COMMENT '是否继承给子目录/文件：1=继承 0=不继承',
  `expire_at`     DATETIME COMMENT '权限过期时间，NULL=永久',
  `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_target_grantee` (`target_type`, `target_id`, `grantee_type`, `grantee_id`),
  INDEX `idx_target` (`target_type`, `target_id`),
  INDEX `idx_grantee` (`grantee_type`, `grantee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件/文件夹权限';

-- 分享链接
CREATE TABLE IF NOT EXISTS `file_share` (
  `id`              BIGINT NOT NULL AUTO_INCREMENT,
  `token`           VARCHAR(64) NOT NULL COMMENT '分享码（唯一）',
  `target_type`     TINYINT NOT NULL COMMENT '1=文件 2=文件夹',
  `target_id`       BIGINT NOT NULL COMMENT '分享目标ID',
  `target_name`     VARCHAR(500) COMMENT '分享目标名称',
  `sharer_id`       BIGINT NOT NULL COMMENT '分享者用户ID',
  `sharer_name`     VARCHAR(100) COMMENT '分享者姓名',
  `share_type`      TINYINT NOT NULL DEFAULT 1 COMMENT '1=内部分享 2=外链分享',
  `password`        VARCHAR(100) COMMENT '访问密码（BCrypt加密存储）',
  `allow_view`      TINYINT NOT NULL DEFAULT 1 COMMENT '允许预览',
  `allow_download`  TINYINT NOT NULL DEFAULT 0 COMMENT '允许下载',
  `allow_upload`    TINYINT NOT NULL DEFAULT 0 COMMENT '允许上传（文件夹分享时）',
  `max_access`      INT COMMENT '最大访问次数，NULL=不限',
  `access_count`    INT NOT NULL DEFAULT 0 COMMENT '已访问次数',
  `expire_at`       DATETIME COMMENT '过期时间，NULL=永久',
  `status`          TINYINT NOT NULL DEFAULT 1 COMMENT '1=有效 2=已撤销',
  `created_at`      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token` (`token`),
  INDEX `idx_sharer_id` (`sharer_id`),
  INDEX `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件分享链接';

-- 操作审计日志
CREATE TABLE IF NOT EXISTS `file_audit_log` (
  `id`          BIGINT NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT NOT NULL COMMENT '操作用户ID',
  `user_name`   VARCHAR(100) COMMENT '操作用户姓名',
  `dept_name`   VARCHAR(200) COMMENT '操作用户所属部门',
  `action`      VARCHAR(50) NOT NULL COMMENT '操作类型：upload/download/view/delete/share/grant/edit/move/copy/rename',
  `target_type` TINYINT COMMENT '1=文件 2=文件夹',
  `target_id`   BIGINT COMMENT '操作目标ID',
  `target_name` VARCHAR(500) COMMENT '操作目标名称',
  `detail`      TEXT COMMENT '操作详情JSON',
  `ip`          VARCHAR(50) COMMENT '操作IP',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_user_action` (`user_id`, `action`),
  INDEX `idx_target` (`target_type`, `target_id`),
  INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件操作审计日志';

-- 标签
CREATE TABLE IF NOT EXISTS `file_tag` (
  `id`          BIGINT NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(100) NOT NULL COMMENT '标签名',
  `color`       VARCHAR(20) COMMENT '标签颜色，如 #409EFF',
  `creator_id`  BIGINT COMMENT '创建者用户ID',
  `use_count`   INT NOT NULL DEFAULT 0 COMMENT '使用次数',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件标签';

-- 收藏
CREATE TABLE IF NOT EXISTS `file_favorite` (
  `id`          BIGINT NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT NOT NULL COMMENT '收藏用户ID',
  `target_type` TINYINT NOT NULL COMMENT '1=文件 2=文件夹',
  `target_id`   BIGINT NOT NULL COMMENT '收藏目标ID',
  `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_target` (`user_id`, `target_type`, `target_id`),
  INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件/文件夹收藏';

-- 初始化系统菜单（文件共享模块）
INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `path`, `component`, `icon`, `sort_no`, `menu_type`, `status`) VALUES
('文件共享', 0, '/files', NULL, 'FolderOpened', 10, 0, 1),
('我的文件', (SELECT id FROM (SELECT id FROM sys_menu WHERE menu_name='文件共享' LIMIT 1) t), '/files/my', 'files/MyFiles', 'Folder', 1, 1, 1),
('共享给我', (SELECT id FROM (SELECT id FROM sys_menu WHERE menu_name='文件共享' LIMIT 1) t), '/files/shared', 'files/SharedFiles', 'Share', 2, 1, 1),
('部门文件', (SELECT id FROM (SELECT id FROM sys_menu WHERE menu_name='文件共享' LIMIT 1) t), '/files/dept', 'files/DeptFiles', 'OfficeBuilding', 3, 1, 1),
('公司文件', (SELECT id FROM (SELECT id FROM sys_menu WHERE menu_name='文件共享' LIMIT 1) t), '/files/company', 'files/CompanyFiles', 'Files', 4, 1, 1),
('最近访问', (SELECT id FROM (SELECT id FROM sys_menu WHERE menu_name='文件共享' LIMIT 1) t), '/files/recent', 'files/RecentFiles', 'Clock', 5, 1, 1),
('回收站', (SELECT id FROM (SELECT id FROM sys_menu WHERE menu_name='文件共享' LIMIT 1) t), '/files/trash', 'files/Trash', 'Delete', 6, 1, 1);
