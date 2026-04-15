-- 文件共享管理系统菜单更新脚本
-- 清空旧菜单，插入新菜单

SET NAMES utf8mb4;

-- 清空菜单表
TRUNCATE TABLE `sys_menu`;

-- 插入新菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
-- 首页
(1, '首页', 0, '/dashboard', 'Dashboard', 'HomeFilled', 1, 'C', NULL),

-- 文件管理
(2, '文件管理', 0, '/files', NULL, 'FolderOpened', 2, 'M', NULL),
(21, '我的文件', 2, '/files/my', 'files/FileManager', 'Folder', 1, 'C', 'files:my:list'),
(22, '共享给我', 2, '/files/shared', 'files/FileManager', 'Share', 2, 'C', 'files:shared:list'),
(23, '部门文件', 2, '/files/dept', 'files/FileManager', 'OfficeBuilding', 3, 'C', 'files:dept:list'),
(24, '公司文件', 2, '/files/company', 'files/FileManager', 'Files', 4, 'C', 'files:company:list'),
(25, '最近访问', 2, '/files/recent', 'files/FileManager', 'Clock', 5, 'C', 'files:recent:list'),
(26, '我的收藏', 2, '/files/favorites', 'files/FileManager', 'Star', 6, 'C', 'files:favorites:list'),
(27, '回收站', 2, '/files/trash', 'files/FileManager', 'Delete', 7, 'C', 'files:trash:list'),

-- 系统管理
(6, '系统管理', 0, '/system', NULL, 'Setting', 3, 'M', NULL),
(61, '用户管理', 6, '/system/user', 'system/User', 'User', 1, 'C', 'system:user:list'),
(62, '角色管理', 6, '/system/role', 'system/Role', 'UserFilled', 2, 'C', 'system:role:list'),
(63, '部门管理', 6, '/system/dept', 'system/Dept', 'OfficeBuilding', 3, 'C', 'system:dept:list'),
(64, '菜单管理', 6, '/system/menu', 'system/Menu', 'Menu', 4, 'C', 'system:menu:list'),
(65, '岗位管理', 6, '/system/position', 'system/Position', 'Coordinate', 5, 'C', 'system:position:list'),
(66, 'OA流程配置', 6, '/system/config', 'system/Config', 'Tools', 6, 'C', 'system:config:list');

-- 用户管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(611, '用户新增', 61, '', NULL, NULL, 1, 'F', 'system:user:add'),
(612, '用户编辑', 61, '', NULL, NULL, 2, 'F', 'system:user:edit'),
(613, '用户删除', 61, '', NULL, NULL, 3, 'F', 'system:user:delete');

-- 角色管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(621, '角色新增', 62, '', NULL, NULL, 1, 'F', 'system:role:add'),
(622, '角色编辑', 62, '', NULL, NULL, 2, 'F', 'system:role:edit'),
(623, '角色删除', 62, '', NULL, NULL, 3, 'F', 'system:role:delete'),
(624, '角色权限', 62, '', NULL, NULL, 4, 'F', 'system:role:permission');

-- 部门管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(631, '部门新增', 63, '', NULL, NULL, 1, 'F', 'system:dept:add'),
(632, '部门编辑', 63, '', NULL, NULL, 2, 'F', 'system:dept:edit'),
(633, '部门删除', 63, '', NULL, NULL, 3, 'F', 'system:dept:delete');

-- 菜单管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(641, '菜单新增', 64, '', NULL, NULL, 1, 'F', 'system:menu:add'),
(642, '菜单编辑', 64, '', NULL, NULL, 2, 'F', 'system:menu:edit'),
(643, '菜单删除', 64, '', NULL, NULL, 3, 'F', 'system:menu:delete');

-- 文件管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `path`, `component`, `icon`, `sort`, `menu_type`, `perms`) VALUES
(211, '文件上传', 21, '', NULL, NULL, 1, 'F', 'files:upload'),
(212, '文件下载', 21, '', NULL, NULL, 2, 'F', 'files:download'),
(213, '文件删除', 21, '', NULL, NULL, 3, 'F', 'files:delete'),
(214, '文件分享', 21, '', NULL, NULL, 4, 'F', 'files:share'),
(215, '权限管理', 21, '', NULL, NULL, 5, 'F', 'files:permission');
