-- 在241服务器MySQL上执行此脚本（需要root权限）
-- mysql -u root -p < init_db_241.sql

-- 创建数据库
CREATE DATABASE IF NOT EXISTS fileshare_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 创建用户并授权
CREATE USER IF NOT EXISTS 'fileshare_admin'@'%' IDENTIFIED BY 'Zh@156088.';
GRANT ALL PRIVILEGES ON fileshare_system.* TO 'fileshare_admin'@'%';
FLUSH PRIVILEGES;

-- 导入数据：mysql -u fileshare_admin -p'Zh@156088.' -h 192.168.17.241 fileshare_system < /tmp/fileshare_backup.sql
