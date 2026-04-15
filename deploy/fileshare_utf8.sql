-- MySQL dump 10.13  Distrib 8.0.44, for Linux (x86_64)
--
-- Host: localhost    Database: file_share
-- ------------------------------------------------------
-- Server version	8.0.44

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `admin_certificate`
--

DROP TABLE IF EXISTS `admin_certificate`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_certificate` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cert_name` varchar(100) NOT NULL COMMENT '证照名称',
  `cert_type` varchar(50) DEFAULT NULL COMMENT '证照类型',
  `cert_no` varchar(100) DEFAULT NULL COMMENT '证照编号',
  `issue_date` date DEFAULT NULL COMMENT '发证日期',
  `expire_date` date DEFAULT NULL COMMENT '到期日期',
  `issue_org` varchar(200) DEFAULT NULL COMMENT '发证机关',
  `keeper_id` bigint DEFAULT NULL COMMENT '保管人ID',
  `location` varchar(100) DEFAULT NULL COMMENT '存放位置',
  `file_url` varchar(255) DEFAULT NULL COMMENT '扫描件URL',
  `remind_days` int DEFAULT '30' COMMENT '提前提醒天数',
  `status` tinyint DEFAULT '1' COMMENT '状态 1有效 0失效',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='证照管理表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_certificate`
--

LOCK TABLES `admin_certificate` WRITE;
/*!40000 ALTER TABLE `admin_certificate` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_certificate` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_leave`
--

DROP TABLE IF EXISTS `admin_leave`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_leave` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `leave_type` varchar(20) NOT NULL COMMENT '类型 annual年假 sick病假 personal事假 marriage婚假 maternity产假 overtime加班 business出差',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `duration` decimal(5,2) DEFAULT NULL COMMENT '时长(天/小时)',
  `reason` varchar(500) DEFAULT NULL COMMENT '原因',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待审批 approved已通过 rejected已拒绝',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人ID',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(255) DEFAULT NULL COMMENT '审批备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='假勤申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_leave`
--

LOCK TABLES `admin_leave` WRITE;
/*!40000 ALTER TABLE `admin_leave` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_leave` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_trainee`
--

DROP TABLE IF EXISTS `admin_trainee`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_trainee` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `batch` varchar(50) DEFAULT NULL COMMENT '批次',
  `mentor_id` bigint DEFAULT NULL COMMENT '导师ID',
  `start_date` date DEFAULT NULL COMMENT '培养开始日期',
  `end_date` date DEFAULT NULL COMMENT '培养结束日期',
  `current_stage` varchar(50) DEFAULT NULL COMMENT '当前阶段',
  `status` varchar(20) DEFAULT 'training' COMMENT '状态 training培养中 completed已结业 terminated终止',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管培生表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_trainee`
--

LOCK TABLES `admin_trainee` WRITE;
/*!40000 ALTER TABLE `admin_trainee` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_trainee` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_trainee_plan`
--

DROP TABLE IF EXISTS `admin_trainee_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_trainee_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `trainee_id` bigint NOT NULL COMMENT '管培生ID',
  `stage` varchar(50) NOT NULL COMMENT '培养阶段',
  `dept_id` bigint DEFAULT NULL COMMENT '轮岗部门ID',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `target` text COMMENT '培养目标',
  `assessment` text COMMENT '考核结果',
  `score` decimal(5,2) DEFAULT NULL COMMENT '评分',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_trainee_id` (`trainee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管培生培养计划表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_trainee_plan`
--

LOCK TABLES `admin_trainee_plan` WRITE;
/*!40000 ALTER TABLE `admin_trainee_plan` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_trainee_plan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_warehouse_category`
--

DROP TABLE IF EXISTS `admin_warehouse_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_warehouse_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_name` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id` bigint DEFAULT '0' COMMENT '父分类ID',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='仓库物资分类表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_warehouse_category`
--

LOCK TABLES `admin_warehouse_category` WRITE;
/*!40000 ALTER TABLE `admin_warehouse_category` DISABLE KEYS */;
INSERT INTO `admin_warehouse_category` VALUES (1,'办公用品',0,1,'2026-03-30 17:27:02'),(2,'电子设备',0,2,'2026-03-30 17:27:02'),(3,'清洁用品',0,3,'2026-03-30 17:27:02'),(4,'文具',1,1,'2026-03-30 17:27:02'),(5,'纸张',1,2,'2026-03-30 17:27:02');
/*!40000 ALTER TABLE `admin_warehouse_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_warehouse_item`
--

DROP TABLE IF EXISTS `admin_warehouse_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_warehouse_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_code` varchar(50) NOT NULL COMMENT '物资编码',
  `item_name` varchar(100) NOT NULL COMMENT '物资名称',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `spec` varchar(100) DEFAULT NULL COMMENT '规格型号',
  `unit` varchar(20) DEFAULT NULL COMMENT '单位',
  `stock` int DEFAULT '0' COMMENT '库存数量',
  `warning_stock` int DEFAULT '10' COMMENT '预警库存',
  `price` decimal(10,2) DEFAULT NULL COMMENT '单价',
  `location` varchar(100) DEFAULT NULL COMMENT '存放位置',
  `status` tinyint DEFAULT '1' COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_item_code` (`item_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='仓库物资表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_warehouse_item`
--

LOCK TABLES `admin_warehouse_item` WRITE;
/*!40000 ALTER TABLE `admin_warehouse_item` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_warehouse_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_warehouse_record`
--

DROP TABLE IF EXISTS `admin_warehouse_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_warehouse_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL COMMENT '物资ID',
  `record_type` varchar(10) NOT NULL COMMENT '类型 in入库 out出库',
  `quantity` int NOT NULL COMMENT '数量',
  `operator_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `applicant_id` bigint DEFAULT NULL COMMENT '申请人ID',
  `reason` varchar(255) DEFAULT NULL COMMENT '原因',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_item_id` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='仓库出入库记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_warehouse_record`
--

LOCK TABLES `admin_warehouse_record` WRITE;
/*!40000 ALTER TABLE `admin_warehouse_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `admin_warehouse_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `biz_project`
--

DROP TABLE IF EXISTS `biz_project`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_project` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '项目ID',
  `project_name` varchar(200) NOT NULL COMMENT '项目名称',
  `project_code` varchar(50) DEFAULT NULL COMMENT '项目编号',
  `project_type` varchar(50) DEFAULT NULL COMMENT '项目类型',
  `manager_id` bigint DEFAULT NULL COMMENT '项目经理ID',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending进行中 completed已完成 suspended暂停',
  `budget` decimal(12,2) DEFAULT NULL COMMENT '项目预算',
  `description` text COMMENT '项目描述',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `biz_project`
--

LOCK TABLES `biz_project` WRITE;
/*!40000 ALTER TABLE `biz_project` DISABLE KEYS */;
/*!40000 ALTER TABLE `biz_project` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `biz_project_member`
--

DROP TABLE IF EXISTS `biz_project_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `biz_project_member` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL COMMENT '项目ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role` varchar(50) DEFAULT NULL COMMENT '项目角色',
  `join_date` date DEFAULT NULL COMMENT '加入日期',
  `leave_date` date DEFAULT NULL COMMENT '离开日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_project_id` (`project_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目成员表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `biz_project_member`
--

LOCK TABLES `biz_project_member` WRITE;
/*!40000 ALTER TABLE `biz_project_member` DISABLE KEYS */;
/*!40000 ALTER TABLE `biz_project_member` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_access_log`
--

DROP TABLE IF EXISTS `file_access_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件访问记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_access_log`
--

LOCK TABLES `file_access_log` WRITE;
/*!40000 ALTER TABLE `file_access_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `file_access_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_audit_log`
--

DROP TABLE IF EXISTS `file_audit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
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
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_time` (`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=87 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件审计日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_audit_log`
--

LOCK TABLES `file_audit_log` WRITE;
/*!40000 ALTER TABLE `file_audit_log` DISABLE KEYS */;
INSERT INTO `file_audit_log` VALUES (1,4,'张三','view',1,1,NULL,NULL,NULL,'2026-04-01 13:20:22'),(2,1,'系统管理员','upload',1,4,'1eabec7c-211e-4236-8a9e-437386381cb9.png',NULL,NULL,'2026-04-01 14:38:40'),(3,1,'系统管理员','rename',1,4,'tux.png','从 1eabec7c-211e-4236-8a9e-437386381cb9.png 重命名为 tux.png',NULL,'2026-04-01 14:49:18'),(4,1,'系统管理员','view',1,4,NULL,NULL,NULL,'2026-04-01 14:55:04'),(5,1,'系统管理员','upload',1,5,'1eabec7c-211e-4236-8a9e-437386381cb9.png',NULL,NULL,'2026-04-01 14:56:29'),(6,1,'系统管理员','delete',1,5,'1eabec7c-211e-4236-8a9e-437386381cb9.png',NULL,NULL,'2026-04-01 14:56:50'),(7,1,'系统管理员','permanent_delete',1,5,'1eabec7c-211e-4236-8a9e-437386381cb9.png',NULL,NULL,'2026-04-01 14:57:01'),(8,1,'系统管理员','rename',1,4,'xjt.png','从 tux.png 重命名为 xjt.png',NULL,'2026-04-01 16:05:28'),(9,1,'系统管理员','view',1,4,NULL,NULL,NULL,'2026-04-01 16:32:01'),(10,1,'系统管理员','view',1,4,NULL,NULL,NULL,'2026-04-01 16:46:51'),(11,1,'系统管理员','upload',1,6,'1eabec7c-211e-4236-8a9e-437386381cb9.png',NULL,NULL,'2026-04-01 17:21:52'),(12,1,'系统管理员','rename',1,6,'xjt.png','from 1eabec7c-211e-4236-8a9e-437386381cb9.png to xjt.png',NULL,'2026-04-01 17:24:35'),(13,4,'张三','view',1,6,NULL,NULL,NULL,'2026-04-01 17:28:05'),(14,4,'张三','download',1,6,NULL,NULL,NULL,'2026-04-01 17:28:29'),(15,4,'张三','upload',1,7,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-01 17:28:41'),(16,4,'张三','move',1,7,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png','move to folder ID: 10',NULL,'2026-04-01 17:29:48'),(17,4,'张三','delete',1,4,'xjt.png',NULL,NULL,'2026-04-01 17:30:06'),(18,4,'张三','delete',1,6,'xjt.png',NULL,NULL,'2026-04-01 17:30:19'),(19,4,'张三','delete',1,7,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-01 17:30:28'),(20,4,'张三','permanent_delete',1,7,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-01 17:30:32'),(21,1,'系统管理员','upload',1,8,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-01 17:31:40'),(22,1,'系统管理员','rename',1,8,'xjt.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to xjt.png',NULL,'2026-04-01 17:44:20'),(23,4,'张三','view',1,8,NULL,NULL,NULL,'2026-04-01 17:45:04'),(24,4,'张三','copy',1,9,'xjt.png','copied from shared file, original ID: 8',NULL,'2026-04-01 17:45:10'),(25,4,'张三','rename',1,9,'zhangsan.png','from xjt.png to zhangsan.png',NULL,'2026-04-01 17:45:39'),(26,1,'系统管理员','upload',1,10,'微信图片_20260212102306_173_33.jpg',NULL,NULL,'2026-04-01 17:48:21'),(27,1,'系统管理员','rename',1,10,'微信图片.jpg','from 微信图片_20260212102306_173_33.jpg to 微信图片.jpg',NULL,'2026-04-01 17:48:33'),(28,4,'张三','view',1,11,NULL,NULL,NULL,'2026-04-01 18:18:06'),(29,4,'张三','view',1,11,NULL,NULL,NULL,'2026-04-01 18:18:56'),(30,4,'张三','delete',1,9,'zhangsan.png',NULL,NULL,'2026-04-01 18:19:32'),(31,4,'张三','delete',1,12,'1775025520226_xjt.png',NULL,NULL,'2026-04-02 09:12:52'),(32,4,'张三','permanent_delete',1,12,'1775025520226_xjt.png',NULL,NULL,'2026-04-02 09:13:15'),(33,5,'许锦涛','upload',1,13,'店铺营业额报表_2025-12-01_2026-01-01.csv',NULL,NULL,'2026-04-02 09:18:48'),(34,5,'许锦涛','upload',1,14,'抽奖活动_三B品牌街区到访礼 (1).png',NULL,NULL,'2026-04-02 09:28:12'),(35,1,'系统管理员','upload',1,15,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 10:04:07'),(36,1,'系统管理员','rename',1,15,'xjt.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to xjt.png',NULL,'2026-04-02 10:04:23'),(37,1,'系统管理员','rename',1,15,'admin.png','from xjt.png to admin.png',NULL,'2026-04-02 10:04:31'),(38,1,'系统管理员','move',1,15,'admin.png','move to folder ID: 15',NULL,'2026-04-02 10:04:54'),(39,4,'张三','view',1,15,NULL,NULL,NULL,'2026-04-02 10:06:53'),(40,4,'张三','upload',1,16,'交易记录_1768795267049.xlsx',NULL,NULL,'2026-04-02 10:07:00'),(41,1,'系统管理员','upload',1,17,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 10:21:15'),(42,1,'系统管理员','rename',1,17,'admin.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to admin.png',NULL,'2026-04-02 10:21:29'),(43,1,'系统管理员','move',1,17,'admin.png','move to folder ID: 16',NULL,'2026-04-02 10:21:47'),(44,4,'张三','upload',1,18,'抽奖活动_三B品牌街区到访礼.png',NULL,NULL,'2026-04-02 10:22:50'),(45,4,'张三','rename',1,18,'zhangsan.png','from 抽奖活动_三B品牌街区到访礼.png to zhangsan.png',NULL,'2026-04-02 10:30:50'),(46,5,'许锦涛','upload',1,19,'会员卡列表_1768797673350.xlsx',NULL,NULL,'2026-04-02 10:33:34'),(47,5,'许锦涛','rename',1,19,'xujintao.xlsx','from 会员卡列表_1768797673350.xlsx to xujintao.xlsx',NULL,'2026-04-02 10:33:44'),(48,5,'许锦涛','view',1,22,NULL,NULL,NULL,'2026-04-02 10:46:53'),(49,5,'许锦涛','view',1,22,NULL,NULL,NULL,'2026-04-02 10:46:59'),(50,5,'许锦涛','view',1,20,NULL,NULL,NULL,'2026-04-02 10:47:17'),(51,1,'系统管理员','upload',1,23,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 11:22:17'),(52,1,'系统管理员','upload',1,24,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 11:40:42'),(53,1,'系统管理员','rename',1,24,'注意事项.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to 注意事项.png',NULL,'2026-04-02 11:41:04'),(54,5,'许锦涛','upload',1,25,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 11:41:41'),(55,5,'许锦涛','rename',1,25,'xujintao.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to xujintao.png',NULL,'2026-04-02 11:41:51'),(56,5,'许锦涛','upload',1,26,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 11:47:01'),(57,5,'许锦涛','delete',1,25,'xujintao.png',NULL,NULL,'2026-04-02 11:47:30'),(58,5,'许锦涛','permanent_delete',1,25,'xujintao.png',NULL,NULL,'2026-04-02 11:47:34'),(59,1,'系统管理员','delete',1,26,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:30:38'),(60,1,'系统管理员','delete',1,28,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:43:35'),(61,1,'系统管理员','permanent_delete',1,28,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:43:39'),(62,1,'系统管理员','upload',1,29,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:44:02'),(63,1,'系统管理员','delete',1,24,'注意事项.png',NULL,NULL,'2026-04-02 14:44:21'),(64,5,'许锦涛','delete',1,26,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:45:06'),(65,5,'许锦涛','permanent_delete',1,26,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:45:10'),(66,5,'许锦涛','upload',1,30,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,NULL,'2026-04-02 14:45:18'),(67,5,'许锦涛','rename',1,30,'xujintaocs.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to xujintaocs.png',NULL,'2026-04-02 14:45:30'),(68,5,'许锦涛','view',1,29,'admin.png',NULL,NULL,'2026-04-02 14:50:07'),(69,5,'许锦涛','download',1,29,'admin.png',NULL,NULL,'2026-04-02 14:50:08'),(70,1,'系统管理员','rename',1,29,'admin.png','from 9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png to admin.png',NULL,'2026-04-02 14:50:43'),(71,5,'许锦涛','upload',1,31,'未命名的设计 (5).png',NULL,NULL,'2026-04-02 14:59:32'),(72,5,'许锦涛','rename',1,31,'测试.png','from 未命名的设计 (5).png to 测试.png',NULL,'2026-04-02 14:59:44'),(73,1,'系统管理员','rename',1,19,'xujintao1.xlsx','from xujintao.xlsx to xujintao1.xlsx',NULL,'2026-04-02 15:02:26'),(74,1,'系统管理员','rename',1,19,'xujintao.xlsx','from xujintao1.xlsx to xujintao.xlsx',NULL,'2026-04-02 15:02:32'),(75,4,'张三','upload',1,32,'未命名的设计.jpg',NULL,NULL,'2026-04-02 15:03:59'),(76,4,'张三','rename',1,32,'zhangsanceshi.jpg','from 未命名的设计.jpg to zhangsanceshi.jpg',NULL,'2026-04-02 15:04:12'),(77,5,'许锦涛','view',1,19,NULL,NULL,NULL,'2026-04-02 15:10:35'),(78,5,'许锦涛','view',1,35,NULL,NULL,NULL,'2026-04-02 15:10:40'),(79,5,'许锦涛','view',1,35,NULL,NULL,NULL,'2026-04-02 15:14:02'),(80,5,'许锦涛','view',1,34,NULL,NULL,NULL,'2026-04-02 15:14:06'),(81,5,'许锦涛','view',1,19,NULL,NULL,NULL,'2026-04-02 15:22:58'),(82,5,'许锦涛','view',1,37,'zhangsan.png',NULL,NULL,'2026-04-02 15:32:25'),(83,5,'许锦涛','view',1,38,'xujintao.xlsx',NULL,NULL,'2026-04-02 15:32:29'),(84,5,'许锦涛','view',1,36,'admin.png',NULL,NULL,'2026-04-02 15:32:36'),(85,1,'系统管理员','delete',1,32,'zhangsanceshi.jpg',NULL,NULL,'2026-04-02 15:43:05'),(86,1,'系统管理员','permanent_delete',1,32,'zhangsanceshi.jpg',NULL,NULL,'2026-04-02 15:43:08');
/*!40000 ALTER TABLE `file_audit_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_favorite`
--

DROP TABLE IF EXISTS `file_favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `file_id` bigint DEFAULT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `target_type` tinyint DEFAULT '1' COMMENT 'ç›®æ ‡ç±»åž‹',
  `target_id` bigint DEFAULT NULL COMMENT 'ç›®æ ‡ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_file` (`user_id`,`file_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件收藏表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_favorite`
--

LOCK TABLES `file_favorite` WRITE;
/*!40000 ALTER TABLE `file_favorite` DISABLE KEYS */;
INSERT INTO `file_favorite` VALUES (1,5,NULL,'2026-04-02 14:45:57',1,29);
/*!40000 ALTER TABLE `file_favorite` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_folder`
--

DROP TABLE IF EXISTS `file_folder`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_folder` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL COMMENT '文件夹名称',
  `parent_id` bigint DEFAULT '0' COMMENT '父文件夹ID',
  `owner_id` bigint NOT NULL COMMENT '所有者ID',
  `owner_type` tinyint DEFAULT '1' COMMENT '所有者类型 1个人 2部门 3公司',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `path` varchar(1000) DEFAULT '/' COMMENT '路径',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint DEFAULT '0',
  `sort_no` int DEFAULT '0' COMMENT 'æŽ’åºå·',
  `owner_name` varchar(100) DEFAULT NULL COMMENT 'æ‰€æœ‰è€…åç§°',
  `dept_name` varchar(100) DEFAULT NULL COMMENT 'éƒ¨é—¨åç§°',
  `level_code` varchar(500) DEFAULT NULL COMMENT 'å±‚çº§è·¯å¾„',
  `remark` varchar(500) DEFAULT NULL COMMENT 'å¤‡æ³¨',
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`),
  KEY `idx_owner` (`owner_id`,`owner_type`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件夹表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_folder`
--

LOCK TABLES `file_folder` WRITE;
/*!40000 ALTER TABLE `file_folder` DISABLE KEYS */;
INSERT INTO `file_folder` VALUES (16,'admin',0,1,1,1,'/','2026-04-02 10:21:34','2026-04-02 10:21:34',0,0,'系统管理员',NULL,'0/16',NULL),(19,'XU',0,5,1,NULL,'/','2026-04-02 15:07:00','2026-04-02 15:07:00',0,0,'许锦涛',NULL,'0/19',NULL),(20,'xujintao',19,5,1,NULL,'/','2026-04-02 15:07:00','2026-04-02 16:33:17',0,0,'许锦涛',NULL,'0/19/20',NULL);
/*!40000 ALTER TABLE `file_folder` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_info`
--

DROP TABLE IF EXISTS `file_info`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_info` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `file_name` varchar(255) NOT NULL COMMENT '文件名',
  `original_name` varchar(255) DEFAULT NULL COMMENT '原始文件名',
  `file_path` varchar(500) DEFAULT '',
  `file_size` bigint DEFAULT '0' COMMENT '文件大小(字节)',
  `file_ext` varchar(50) DEFAULT NULL COMMENT '文件扩展名',
  `mime_type` varchar(100) DEFAULT NULL COMMENT 'MIME类型',
  `folder_id` bigint DEFAULT NULL COMMENT '所属文件夹ID',
  `uploader_id` bigint NOT NULL COMMENT '上传者ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `scope` tinyint DEFAULT '1' COMMENT '范围 1个人 2部门 3公司',
  `version` int DEFAULT '1' COMMENT '版本号',
  `deleted` tinyint DEFAULT '0' COMMENT '是否删除 0否 1是',
  `deleted_at` datetime DEFAULT NULL COMMENT '删除时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `status` tinyint DEFAULT '1' COMMENT 'çŠ¶æ€ 0ç¦ç”¨ 1å¯ç”¨',
  `download_count` int DEFAULT '0',
  `view_count` int DEFAULT '0',
  `storage_path` varchar(500) DEFAULT NULL COMMENT 'MinIOå­˜å‚¨è·¯å¾„',
  `storage_bucket` varchar(100) DEFAULT NULL COMMENT 'MinIO Bucketåç§°',
  `uploader_name` varchar(100) DEFAULT NULL COMMENT 'ä¸Šä¼ è€…å§“å',
  `dept_name` varchar(100) DEFAULT NULL COMMENT 'éƒ¨é—¨åç§°',
  `description` varchar(500) DEFAULT NULL COMMENT 'æ–‡ä»¶æè¿°',
  `md5` varchar(64) DEFAULT NULL COMMENT 'æ–‡ä»¶MD5',
  `oa_process_no` varchar(100) DEFAULT NULL COMMENT 'OAæµç¨‹ç¼–å·',
  `oa_process_type` varchar(100) DEFAULT NULL COMMENT 'OAæµç¨‹ç±»åž‹',
  `tag_ids` varchar(500) DEFAULT NULL COMMENT 'æ ‡ç­¾IDåˆ—è¡¨',
  PRIMARY KEY (`id`),
  KEY `idx_folder` (`folder_id`),
  KEY `idx_uploader` (`uploader_id`),
  KEY `idx_dept` (`dept_id`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=40 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_info`
--

LOCK TABLES `file_info` WRITE;
/*!40000 ALTER TABLE `file_info` DISABLE KEYS */;
INSERT INTO `file_info` VALUES (17,'admin.png',NULL,'',112839,'png','image/png',16,1,1,1,1,0,NULL,'2026-04-02 10:21:15','2026-04-02 10:21:47',1,0,0,'fileshare/1_admin/admin/1775096474670_admin.png',NULL,'系统管理员',NULL,NULL,NULL,NULL,NULL,NULL),(18,'zhangsan.png',NULL,'',102273,'png','image/png',16,4,NULL,1,1,0,NULL,'2026-04-02 10:22:50','2026-04-02 10:30:50',1,0,0,'fileshare/1_admin/admin/1775096569910_zhangsan.png',NULL,'张三',NULL,NULL,NULL,NULL,NULL,NULL),(24,'注意事项.png',NULL,'',112839,'png','image/png',NULL,1,11,3,1,0,NULL,'2026-04-02 11:40:42','2026-04-02 14:44:24',1,0,0,'fileshare/company/1775101241673_注意事项.png',NULL,'系统管理员','总公司',NULL,NULL,NULL,NULL,NULL),(29,'admin.png',NULL,'',112839,'png','image/png',NULL,1,11,2,1,0,NULL,'2026-04-02 14:44:02','2026-04-02 14:50:43',1,1,1,'fileshare/dept/人力行政管理中心/1775112241677_admin.png',NULL,'系统管理员','人力行政管理中心',NULL,NULL,NULL,NULL,NULL),(30,'xujintaocs.png',NULL,'',112839,'png','image/png',NULL,5,11,2,1,0,NULL,'2026-04-02 14:45:18','2026-04-02 14:45:30',1,0,0,'fileshare/dept/人力行政管理中心/1775112318317_xujintaocs.png',NULL,'许锦涛','人力行政管理中心',NULL,NULL,NULL,NULL,NULL),(31,'测试.png',NULL,'',2831964,'png','image/png',NULL,5,11,2,1,0,NULL,'2026-04-02 14:59:32','2026-04-02 14:59:44',1,0,0,'fileshare/dept/人力行政管理中心/1775113171663_测试.png',NULL,'许锦涛','人力行政管理中心',NULL,NULL,NULL,NULL,NULL),(36,'admin.png',NULL,'',112839,'png',NULL,20,5,NULL,1,1,0,NULL,'2026-04-02 15:21:43','2026-04-02 16:33:17',1,0,1,'fileshare/212_xujintao/XU/xujintao/1775096474670_admin.png','zhongheng','许锦涛',NULL,NULL,NULL,NULL,NULL,NULL),(37,'zhangsan.png',NULL,'',102273,'png',NULL,20,5,NULL,1,1,0,NULL,'2026-04-02 15:21:43','2026-04-02 16:33:17',1,0,1,'fileshare/212_xujintao/XU/xujintao/1775096569910_zhangsan.png','zhongheng','许锦涛',NULL,NULL,NULL,NULL,NULL,NULL),(38,'xujintao.xlsx',NULL,'',4340,'xlsx',NULL,20,5,NULL,1,1,0,NULL,'2026-04-02 15:32:17','2026-04-02 16:33:17',1,0,1,'fileshare/212_xujintao/XU/xujintao/1775097213963_xujintao.xlsx','zhongheng','许锦涛',NULL,NULL,NULL,NULL,NULL,NULL),(39,'xujintao.xlsx',NULL,'',4340,'xlsx',NULL,16,1,1,1,1,0,NULL,'2026-04-02 15:38:24','2026-04-02 15:38:24',1,0,0,'fileshare/1_admin/admin/1775097213963_xujintao.xlsx','zhongheng','系统管理员',NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `file_info` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_permission`
--

DROP TABLE IF EXISTS `file_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `target_type` tinyint NOT NULL COMMENT '目标类型 1文件 2文件夹',
  `target_id` bigint NOT NULL COMMENT '目标ID',
  `grantee_type` tinyint NOT NULL COMMENT '授权对象类型 1用户 2部门 3全员',
  `grantee_id` bigint DEFAULT NULL COMMENT '授权对象ID',
  `can_view` tinyint DEFAULT '1' COMMENT '查看权限',
  `can_download` tinyint DEFAULT '0' COMMENT '下载权限',
  `can_edit` tinyint DEFAULT '0' COMMENT '编辑权限',
  `can_delete` tinyint DEFAULT '0' COMMENT '删除权限',
  `can_share` tinyint DEFAULT '0' COMMENT '分享权限',
  `can_grant` tinyint DEFAULT '0' COMMENT '再授权权限',
  `grantor_id` bigint NOT NULL COMMENT '授权者ID',
  `expire_at` datetime DEFAULT NULL COMMENT '过期时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `grantee_name` varchar(100) DEFAULT NULL COMMENT 'è¢«æŽˆæƒäººå§“å',
  `grantor_name` varchar(100) DEFAULT NULL COMMENT 'æŽˆæƒäººå§“å',
  `can_upload` tinyint DEFAULT '0' COMMENT 'ä¸Šä¼ æƒé™',
  `inherit` tinyint DEFAULT '0' COMMENT 'æ˜¯å¦ç»§æ‰¿',
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_grantee` (`grantee_type`,`grantee_id`)
) ENGINE=InnoDB AUTO_INCREMENT=67 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_permission`
--

LOCK TABLES `file_permission` WRITE;
/*!40000 ALTER TABLE `file_permission` DISABLE KEYS */;
INSERT INTO `file_permission` VALUES (1,2,1,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 11:36:59','系统管理员','系统管理员',1,1),(2,2,2,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 11:36:59','系统管理员','系统管理员',1,1),(3,2,3,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 11:36:59','系统管理员','系统管理员',1,1),(4,1,1,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 11:36:59','系统管理员','系统管理员',1,1),(5,1,2,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 11:36:59','系统管理员','系统管理员',1,1),(6,1,3,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 11:36:59','系统管理员','系统管理员',1,1),(7,1,1,1,297,1,1,1,1,0,0,1,NULL,'2026-04-01 13:20:01','张三','系统管理员',1,1),(8,2,4,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 13:21:08','系统管理员','系统管理员',1,1),(9,2,5,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 14:37:51','系统管理员','系统管理员',1,1),(11,1,5,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 14:56:29','系统管理员','系统管理员',1,1),(12,2,6,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 16:46:19','系统管理员','系统管理员',1,1),(13,2,7,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 16:58:27','系统管理员','系统管理员',1,1),(14,2,8,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 16:59:19','系统管理员','系统管理员',1,1),(16,2,9,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 17:10:55','张三','张三',1,1),(17,1,6,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 17:21:52','系统管理员','系统管理员',1,1),(18,1,6,1,297,1,1,0,1,1,0,1,NULL,'2026-04-01 17:25:04','张三','系统管理员',0,1),(19,1,7,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 17:28:41','张三','张三',1,1),(20,2,10,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 17:28:57','张三','张三',1,1),(21,1,8,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 17:31:40','系统管理员','系统管理员',1,1),(23,1,9,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 17:45:10','张三','张三',1,1),(25,2,11,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 17:48:06','系统管理员','系统管理员',1,1),(26,1,10,1,1,1,1,1,1,1,1,1,NULL,'2026-04-01 17:48:21','系统管理员','系统管理员',1,1),(27,2,12,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 18:17:55','张三','张三',1,1),(28,2,13,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 18:17:55','张三','张三',1,1),(29,1,11,1,297,1,1,1,1,1,1,4,NULL,'2026-04-01 18:17:55','张三','张三',1,1),(32,2,14,1,297,1,1,1,1,1,1,4,NULL,'2026-04-02 08:57:59','张三','张三',1,1),(33,1,12,1,297,1,1,1,1,1,1,4,NULL,'2026-04-02 09:11:54','张三','张三',1,1),(34,1,13,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 09:18:48','许锦涛','许锦涛',1,1),(35,1,14,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 09:28:12','许锦涛','许锦涛',1,1),(36,1,15,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 10:04:07','系统管理员','系统管理员',1,1),(37,2,15,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 10:04:43','系统管理员','系统管理员',1,1),(38,2,15,2,11,1,1,1,1,1,1,1,NULL,'2026-04-02 10:05:22','人力行政管理中心','系统管理员',1,1),(39,1,16,1,297,1,1,1,1,1,1,4,NULL,'2026-04-02 10:07:00','张三','张三',1,1),(40,1,17,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 10:21:15','系统管理员','系统管理员',1,1),(41,2,16,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 10:21:34','系统管理员','系统管理员',1,1),(42,2,16,2,11,1,1,1,0,0,0,1,NULL,'2026-04-02 10:22:04','人力行政管理中心','系统管理员',1,1),(43,1,18,1,297,1,1,1,1,1,1,4,NULL,'2026-04-02 10:22:50','张三','张三',1,1),(47,1,20,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 10:36:26','许锦涛','许锦涛',1,1),(48,1,21,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 10:36:26','许锦涛','许锦涛',1,1),(49,1,22,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 10:36:26','许锦涛','许锦涛',1,1),(50,1,23,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 11:22:17','系统管理员','系统管理员',1,1),(51,1,24,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 11:40:42','系统管理员','系统管理员',1,1),(52,1,25,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 11:41:41','许锦涛','许锦涛',1,1),(53,1,26,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 11:47:01','许锦涛','许锦涛',1,1),(54,1,29,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 14:44:02','系统管理员','系统管理员',1,1),(55,1,30,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 14:45:18','许锦涛','许锦涛',1,1),(56,1,31,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 14:59:32','许锦涛','许锦涛',1,1),(57,1,32,1,297,1,1,1,1,1,1,4,NULL,'2026-04-02 15:03:59','张三','张三',1,1),(58,2,19,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:07:00','许锦涛','许锦涛',1,1),(59,2,20,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:07:00','许锦涛','许锦涛',1,1),(60,1,33,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:07:00','许锦涛','许锦涛',1,1),(61,1,34,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:07:00','许锦涛','许锦涛',1,1),(62,1,35,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:07:00','许锦涛','许锦涛',1,1),(63,1,36,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:21:43','许锦涛','许锦涛',1,1),(64,1,37,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:21:43','许锦涛','许锦涛',1,1),(65,1,38,1,212,1,1,1,1,1,1,5,NULL,'2026-04-02 15:32:17','许锦涛','许锦涛',1,1),(66,1,39,1,1,1,1,1,1,1,1,1,NULL,'2026-04-02 15:38:24','系统管理员','系统管理员',1,1);
/*!40000 ALTER TABLE `file_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_permission_exclude`
--

DROP TABLE IF EXISTS `file_permission_exclude`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_permission_exclude` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `target_type` tinyint NOT NULL COMMENT 'ç›®æ ‡ç±»åž‹ 1æ–‡ä»¶ 2æ–‡ä»¶å¤¹',
  `target_id` bigint NOT NULL COMMENT 'ç›®æ ‡ID',
  `grantee_type` tinyint NOT NULL COMMENT 'è¢«æŽ’é™¤ç±»åž‹ 1ç”¨æˆ· 2éƒ¨é—¨ 4å…¨å‘˜',
  `grantee_id` bigint DEFAULT NULL COMMENT 'è¢«æŽ’é™¤ID',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_target_grantee` (`target_type`,`target_id`,`grantee_type`,`grantee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æƒé™æŽ’é™¤è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_permission_exclude`
--

LOCK TABLES `file_permission_exclude` WRITE;
/*!40000 ALTER TABLE `file_permission_exclude` DISABLE KEYS */;
/*!40000 ALTER TABLE `file_permission_exclude` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_share`
--

DROP TABLE IF EXISTS `file_share`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_share` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `token` varchar(64) NOT NULL COMMENT 'åˆ†äº«ä»¤ç‰Œ',
  `target_type` tinyint NOT NULL DEFAULT '1' COMMENT 'ç›®æ ‡ç±»åž‹ 1æ–‡ä»¶ 2æ–‡ä»¶å¤¹',
  `target_id` bigint NOT NULL COMMENT 'ç›®æ ‡ID',
  `target_name` varchar(255) DEFAULT NULL COMMENT 'ç›®æ ‡åç§°',
  `sharer_id` bigint NOT NULL COMMENT 'åˆ†äº«è€…ID',
  `sharer_name` varchar(100) DEFAULT NULL COMMENT 'åˆ†äº«è€…å§“å',
  `share_type` tinyint DEFAULT '2' COMMENT 'åˆ†äº«ç±»åž‹ 1æŒ‡å®šç”¨æˆ· 2é“¾æŽ¥åˆ†äº«',
  `password` varchar(255) DEFAULT NULL COMMENT 'è®¿é—®å¯†ç (åŠ å¯†åŽ)',
  `allow_view` tinyint DEFAULT '1' COMMENT 'å…è®¸é¢„è§ˆ',
  `allow_download` tinyint DEFAULT '0' COMMENT 'å…è®¸ä¸‹è½½',
  `allow_upload` tinyint DEFAULT '0' COMMENT 'å…è®¸ä¸Šä¼ ',
  `max_access` int DEFAULT NULL COMMENT 'æœ€å¤§è®¿é—®æ¬¡æ•°',
  `access_count` int DEFAULT '0' COMMENT 'å·²è®¿é—®æ¬¡æ•°',
  `expire_at` datetime DEFAULT NULL COMMENT 'è¿‡æœŸæ—¶é—´',
  `status` tinyint DEFAULT '1' COMMENT 'çŠ¶æ€ 0æ’¤é”€ 1æœ‰æ•ˆ',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token` (`token`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_sharer` (`sharer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æ–‡ä»¶åˆ†äº«è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_share`
--

LOCK TABLES `file_share` WRITE;
/*!40000 ALTER TABLE `file_share` DISABLE KEYS */;
INSERT INTO `file_share` VALUES (1,'3f1dbf1e31044a0ca4d490dabe42798e',1,8,'xjt.png',4,'张三',2,'$2a$10$c/bvs8ahtQ7C9JeamBBEdOeAwEtuJmj0iq2NL9LWYik8nB2nRXuwS',1,0,0,NULL,1,NULL,1,'2026-04-01 17:46:32'),(2,'2d7e3c26d5e74654959c6bff981ef057',1,9,'zhangsan.png',4,'张三',2,'$2a$10$.drHag03.zkuOEEd5uwFUel7Y0iE.z0toNIPD9xPV8OSqYLnGZxu.',1,1,0,NULL,4,NULL,1,'2026-04-02 09:00:10');
/*!40000 ALTER TABLE `file_share` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_share_dismiss`
--

DROP TABLE IF EXISTS `file_share_dismiss`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_share_dismiss` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `target_type` int NOT NULL COMMENT '1=file 2=folder',
  `target_id` bigint NOT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_target` (`user_id`,`target_type`,`target_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ç”¨æˆ·éšè—çš„å…±äº«é¡¹';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_share_dismiss`
--

LOCK TABLES `file_share_dismiss` WRITE;
/*!40000 ALTER TABLE `file_share_dismiss` DISABLE KEYS */;
INSERT INTO `file_share_dismiss` VALUES (1,4,2,6,'2026-04-01 18:19:08'),(2,4,1,8,'2026-04-01 18:19:12');
/*!40000 ALTER TABLE `file_share_dismiss` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_tag`
--

DROP TABLE IF EXISTS `file_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL COMMENT 'æ ‡ç­¾åç§°',
  `color` varchar(20) DEFAULT '#409eff' COMMENT 'æ ‡ç­¾é¢œè‰²',
  `creator_id` bigint DEFAULT NULL COMMENT 'åˆ›å»ºè€…ID',
  `use_count` int DEFAULT '0' COMMENT 'ä½¿ç”¨æ¬¡æ•°',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æ–‡ä»¶æ ‡ç­¾è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_tag`
--

LOCK TABLES `file_tag` WRITE;
/*!40000 ALTER TABLE `file_tag` DISABLE KEYS */;
/*!40000 ALTER TABLE `file_tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `file_version`
--

DROP TABLE IF EXISTS `file_version`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `file_version` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `file_id` bigint NOT NULL COMMENT 'æ–‡ä»¶ID',
  `version` int NOT NULL COMMENT 'ç‰ˆæœ¬å·',
  `file_name` varchar(500) DEFAULT NULL COMMENT 'æ–‡ä»¶å',
  `file_size` bigint DEFAULT '0' COMMENT 'æ–‡ä»¶å¤§å°',
  `storage_bucket` varchar(100) DEFAULT NULL COMMENT 'å­˜å‚¨æ¡¶',
  `storage_path` varchar(500) DEFAULT NULL COMMENT 'å­˜å‚¨è·¯å¾„',
  `md5` varchar(64) DEFAULT NULL COMMENT 'MD5',
  `uploader_id` bigint NOT NULL COMMENT 'ä¸Šä¼ è€…ID',
  `uploader_name` varchar(100) DEFAULT NULL COMMENT 'ä¸Šä¼ è€…å§“å',
  `remark` varchar(500) DEFAULT NULL COMMENT 'å¤‡æ³¨',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_file` (`file_id`),
  KEY `idx_version` (`file_id`,`version`)
) ENGINE=InnoDB AUTO_INCREMENT=27 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æ–‡ä»¶ç‰ˆæœ¬è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `file_version`
--

LOCK TABLES `file_version` WRITE;
/*!40000 ALTER TABLE `file_version` DISABLE KEYS */;
INSERT INTO `file_version` VALUES (1,4,1,'xjt.png',91796,NULL,'fileshare/297_zhangsan/1775025520226_xjt.png',NULL,1,'系统管理员','初始版本','2026-04-01 14:38:40'),(13,17,1,'admin.png',112839,NULL,'fileshare/1_admin/admin/1775096474670_admin.png',NULL,1,'系统管理员','initial version','2026-04-02 10:21:15'),(14,18,1,'zhangsan.png',102273,NULL,'fileshare/1_admin/admin/1775096569910_zhangsan.png',NULL,4,'张三','initial version','2026-04-02 10:22:50'),(15,19,1,'xujintao.xlsx',4340,NULL,'fileshare/1_admin/admin/1775097213963_xujintao.xlsx',NULL,5,'许锦涛','initial version','2026-04-02 10:33:34'),(16,20,1,'admin.png',112839,NULL,'fileshare/212_xujintao/XU/xujintao/1775096474670_admin.png',NULL,5,'许锦涛','copied from shared folder','2026-04-02 10:36:26'),(17,21,1,'zhangsan.png',102273,NULL,'fileshare/212_xujintao/XU/xujintao/1775096569910_zhangsan.png',NULL,5,'许锦涛','copied from shared folder','2026-04-02 10:36:26'),(18,22,1,'xujintao.xlsx',4340,NULL,'fileshare/212_xujintao/XU/xujintao/1775097213963_xujintao.xlsx',NULL,5,'许锦涛','copied from shared folder','2026-04-02 10:36:26'),(19,23,1,'9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',112839,NULL,'fileshare/dept/总公司/1775100136544_9a035ab6-2f98-49e3-aaa0-627449e6e1d4.png',NULL,1,'系统管理员','initial version','2026-04-02 11:22:17'),(20,24,1,'注意事项.png',112839,NULL,'fileshare/company/1775101241673_注意事项.png',NULL,1,'系统管理员','initial version','2026-04-02 11:40:42'),(23,29,1,'admin.png',112839,NULL,'fileshare/dept/人力行政管理中心/1775112241677_admin.png',NULL,1,'系统管理员','initial version','2026-04-02 14:44:02'),(24,30,1,'xujintaocs.png',112839,NULL,'fileshare/dept/人力行政管理中心/1775112318317_xujintaocs.png',NULL,5,'许锦涛','initial version','2026-04-02 14:45:18'),(25,31,1,'测试.png',2831964,NULL,'fileshare/dept/人力行政管理中心/1775113171663_测试.png',NULL,5,'许锦涛','initial version','2026-04-02 14:59:32');
/*!40000 ALTER TABLE `file_version` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_application_form`
--

DROP TABLE IF EXISTS `hr_application_form`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_application_form` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint DEFAULT NULL COMMENT '关联候选人ID',
  `apply_position` varchar(100) DEFAULT NULL COMMENT '应聘职位',
  `name` varchar(50) DEFAULT NULL COMMENT '姓名',
  `gender` varchar(10) DEFAULT NULL COMMENT '性别',
  `birth_date` varchar(20) DEFAULT NULL COMMENT '出生年月',
  `marital_status` varchar(20) DEFAULT NULL COMMENT '婚姻状况',
  `ethnicity` varchar(20) DEFAULT NULL COMMENT '民族',
  `education` varchar(50) DEFAULT NULL COMMENT '最高学历',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `height` varchar(20) DEFAULT NULL COMMENT '身高(cm)',
  `weight` varchar(20) DEFAULT NULL COMMENT '体重(kg)',
  `political_status` varchar(20) DEFAULT NULL COMMENT '政治面貌',
  `native_place` varchar(100) DEFAULT NULL COMMENT '籍贯',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号码',
  `domicile` varchar(200) DEFAULT NULL COMMENT '户口所在地',
  `current_address` varchar(200) DEFAULT NULL COMMENT '现住地址',
  `emergency_contact` varchar(50) DEFAULT NULL COMMENT '紧急联系人',
  `emergency_relation` varchar(20) DEFAULT NULL COMMENT '与联系人关系',
  `emergency_phone` varchar(20) DEFAULT NULL COMMENT '紧急联系人联系方式',
  `education_history` text COMMENT '教育经历(JSON)',
  `work_history` text COMMENT '工作经历(JSON)',
  `family_members` text COMMENT '家庭关系(JSON)',
  `foreign_language` varchar(20) DEFAULT NULL COMMENT '外语水平',
  `computer_skills` varchar(100) DEFAULT NULL COMMENT '电脑软件技能',
  `has_relative_in_company` varchar(10) DEFAULT NULL COMMENT '是否有亲属在公司任职',
  `relative_name` varchar(50) DEFAULT NULL COMMENT '亲属姓名',
  `relative_position` varchar(50) DEFAULT NULL COMMENT '亲属任职',
  `has_infectious_disease` varchar(10) DEFAULT NULL COMMENT '是否有传染病',
  `has_major_illness` varchar(10) DEFAULT NULL COMMENT '最近两年是否有重大疾病',
  `can_overtime` varchar(10) DEFAULT NULL COMMENT '能否接受加班',
  `can_business_trip` varchar(10) DEFAULT NULL COMMENT '能否接受出差',
  `can_relocate` varchar(10) DEFAULT NULL COMMENT '能否接受调岗',
  `expected_salary` varchar(50) DEFAULT NULL COMMENT '期望薪资',
  `expected_start_date` varchar(50) DEFAULT NULL COMMENT '预计到岗时间',
  `signature` longtext COMMENT '签名(base64图片)',
  `sign_date` varchar(20) DEFAULT NULL COMMENT '签名日期',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待处理 processed已处理',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='应聘登记表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_application_form`
--

LOCK TABLES `hr_application_form` WRITE;
/*!40000 ALTER TABLE `hr_application_form` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_application_form` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_attendance`
--

DROP TABLE IF EXISTS `hr_attendance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_attendance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `attendance_date` date NOT NULL COMMENT '考勤日期',
  `check_in_time` datetime DEFAULT NULL COMMENT '签到时间',
  `check_out_time` datetime DEFAULT NULL COMMENT '签退时间',
  `status` varchar(20) DEFAULT 'normal' COMMENT '状态 normal正常 late迟到 early早退 absent缺勤',
  `work_hours` decimal(4,2) DEFAULT NULL COMMENT '实际工时',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_date` (`emp_id`,`attendance_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_attendance`
--

LOCK TABLES `hr_attendance` WRITE;
/*!40000 ALTER TABLE `hr_attendance` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_attendance` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_background_check`
--

DROP TABLE IF EXISTS `hr_background_check`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_background_check` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `check_date` date DEFAULT NULL COMMENT '调查日期',
  `check_agency` varchar(200) DEFAULT NULL COMMENT '调查机构',
  `edu_verified` tinyint DEFAULT '0' COMMENT '学历是否验证 0否 1是',
  `work_verified` tinyint DEFAULT '0' COMMENT '工作经历是否验证 0否 1是',
  `criminal_check` tinyint DEFAULT '0' COMMENT '无犯罪记录 0否 1是',
  `credit_check` tinyint DEFAULT '0' COMMENT '征信正常 0否 1是',
  `result` varchar(20) DEFAULT 'pending' COMMENT '调查结果 pending进行中 pass通过 fail不通过',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='背景调查表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_background_check`
--

LOCK TABLES `hr_background_check` WRITE;
/*!40000 ALTER TABLE `hr_background_check` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_background_check` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_bank`
--

DROP TABLE IF EXISTS `hr_bank`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_bank` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `bank_name` varchar(50) NOT NULL COMMENT '银行名称',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='银行表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_bank`
--

LOCK TABLES `hr_bank` WRITE;
/*!40000 ALTER TABLE `hr_bank` DISABLE KEYS */;
INSERT INTO `hr_bank` VALUES (1,'中国银行',1,'2026-03-30 17:27:01'),(2,'工商银行',2,'2026-03-30 17:27:01'),(3,'建设银行',3,'2026-03-30 17:27:01'),(4,'农业银行',4,'2026-03-30 17:27:01'),(5,'交通银行',5,'2026-03-30 17:27:01'),(6,'招商银行',6,'2026-03-30 17:27:01'),(7,'浦发银行',7,'2026-03-30 17:27:01'),(8,'民生银行',8,'2026-03-30 17:27:01'),(9,'中信银行',9,'2026-03-30 17:27:01'),(10,'光大银行',10,'2026-03-30 17:27:01'),(11,'邮储银行',11,'2026-03-30 17:27:01');
/*!40000 ALTER TABLE `hr_bank` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_candidate`
--

DROP TABLE IF EXISTS `hr_candidate`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_candidate` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '候选人ID',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `gender` char(1) DEFAULT NULL COMMENT '性别 M男 F女',
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号',
  `birthday` date DEFAULT NULL COMMENT '出生日期',
  `education` varchar(50) DEFAULT NULL COMMENT '学历',
  `school` varchar(100) DEFAULT NULL COMMENT '毕业院校',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `work_years` int DEFAULT '0' COMMENT '工作年限',
  `current_company` varchar(200) DEFAULT NULL COMMENT '当前公司',
  `current_position` varchar(100) DEFAULT NULL COMMENT '当前职位',
  `apply_position` varchar(100) DEFAULT NULL COMMENT '应聘职位',
  `apply_dept_id` bigint DEFAULT NULL COMMENT '应聘部门ID',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID（用户选择的项目）',
  `expected_salary` varchar(50) DEFAULT NULL COMMENT '期望薪资',
  `source` varchar(50) DEFAULT NULL COMMENT '来源 website官网 boss招聘平台 internal内推 headhunt猎头',
  `referrer` varchar(50) DEFAULT NULL COMMENT '推荐人',
  `resume_url` varchar(255) DEFAULT NULL COMMENT '简历附件',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待处理 interviewing面试中 offered已发offer onboarding入职中 hired已入职 rejected已淘汰 withdrawn已撤回',
  `current_step` int DEFAULT '1' COMMENT '当前步骤 1面试邀约 2面试记录 3背景调查 4入职Offer 5入职办理 6转正办理 7续签办理 8离职办理',
  `emp_id` bigint DEFAULT NULL COMMENT '关联员工ID(入职后)',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_phone` (`phone`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='招聘候选人表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_candidate`
--

LOCK TABLES `hr_candidate` WRITE;
/*!40000 ALTER TABLE `hr_candidate` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_candidate` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_contract_renewal`
--

DROP TABLE IF EXISTS `hr_contract_renewal`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_contract_renewal` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `old_contract_end` date DEFAULT NULL COMMENT '原合同到期日',
  `new_contract_start` date DEFAULT NULL COMMENT '新合同开始日',
  `new_contract_end` date DEFAULT NULL COMMENT '新合同结束日',
  `contract_type` varchar(20) DEFAULT 'fixed' COMMENT '合同类型 fixed固定期限 indefinite无固定期限',
  `salary_adjust` decimal(10,2) DEFAULT NULL COMMENT '薪资调整',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待签 signed已签 rejected已拒绝',
  `sign_date` date DEFAULT NULL COMMENT '签订日期',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='合同续签表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_contract_renewal`
--

LOCK TABLES `hr_contract_renewal` WRITE;
/*!40000 ALTER TABLE `hr_contract_renewal` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_contract_renewal` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_employee`
--

DROP TABLE IF EXISTS `hr_employee`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_employee` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '员工ID',
  `emp_no` varchar(50) NOT NULL COMMENT '工号',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `gender` char(1) DEFAULT NULL COMMENT '性别 M男 F女',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号',
  `birthday` date DEFAULT NULL COMMENT '出生日期',
  `ethnicity` varchar(20) DEFAULT NULL COMMENT '民族',
  `id_card_address` varchar(255) DEFAULT NULL COMMENT '身份证地址',
  `id_card_expiry` date DEFAULT NULL COMMENT '证件有效期',
  `id_card_front` varchar(255) DEFAULT NULL COMMENT '身份证正面图片',
  `id_card_back` varchar(255) DEFAULT NULL COMMENT '身份证反面图片',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `address` varchar(255) DEFAULT NULL COMMENT '现住址',
  `marital_status` varchar(20) DEFAULT NULL COMMENT '婚姻状况 single未婚 married已婚 divorced离异',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position` varchar(100) DEFAULT NULL COMMENT '职位',
  `work_location` varchar(100) DEFAULT NULL COMMENT '办公地点',
  `entry_date` date DEFAULT NULL COMMENT '入职日期',
  `regular_date` date DEFAULT NULL COMMENT '转正日期',
  `leave_date` date DEFAULT NULL COMMENT '离职日期',
  `contract_start` date DEFAULT NULL COMMENT '合同开始日期',
  `contract_end` date DEFAULT NULL COMMENT '合同结束日期',
  `education` varchar(50) DEFAULT NULL COMMENT '学历',
  `school` varchar(100) DEFAULT NULL COMMENT '毕业院校',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `emergency_contact` varchar(50) DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(20) DEFAULT NULL COMMENT '紧急联系电话',
  `status` varchar(20) DEFAULT 'active' COMMENT '状态 active在职 probation试用期 resigned离职',
  `user_id` bigint DEFAULT NULL COMMENT '关联用户ID',
  `avatar` varchar(255) DEFAULT NULL COMMENT '照片',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_no` (`emp_no`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工花名册';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_employee`
--

LOCK TABLES `hr_employee` WRITE;
/*!40000 ALTER TABLE `hr_employee` DISABLE KEYS */;
INSERT INTO `hr_employee` VALUES (1,'EMP001','张三','M',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'13800138001',NULL,NULL,NULL,4,'高级工程师',NULL,'2022-03-15',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'active',NULL,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(2,'EMP002','李四','M',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'13800138002',NULL,NULL,NULL,4,'工程师',NULL,'2023-01-10',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'active',NULL,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(3,'EMP003','王五','F',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'13800138003',NULL,NULL,NULL,2,'HR专员',NULL,'2023-06-01',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'active',NULL,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02');
/*!40000 ALTER TABLE `hr_employee` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_interview`
--

DROP TABLE IF EXISTS `hr_interview`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_interview` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `hr_review` text COMMENT 'HR资格审查意见',
  `hr_review_sign` varchar(50) DEFAULT NULL COMMENT 'HR签名',
  `dept_evaluation` text COMMENT '用人部门面试评估',
  `dept_interviewer_sign` varchar(50) DEFAULT NULL COMMENT '用人部门面试官签名',
  `hr_evaluation` text COMMENT 'HR面试评估',
  `hr_interviewer_sign` varchar(50) DEFAULT NULL COMMENT 'HR面试官签名',
  `leader_opinion` text COMMENT '分管领导意见',
  `vice_president_opinion` text COMMENT '集团副总(HR)意见',
  `hire_position` varchar(100) DEFAULT NULL COMMENT '录用岗位',
  `entry_date` varchar(20) DEFAULT NULL COMMENT '入职日期',
  `probation_months` int DEFAULT '3' COMMENT '试用期月数',
  `probation_start` varchar(20) DEFAULT NULL COMMENT '试用期开始日期',
  `probation_end` varchar(20) DEFAULT NULL COMMENT '试用期结束日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试评价表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_interview`
--

LOCK TABLES `hr_interview` WRITE;
/*!40000 ALTER TABLE `hr_interview` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_interview` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_interview_invite`
--

DROP TABLE IF EXISTS `hr_interview_invite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_interview_invite` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `interview_time` datetime DEFAULT NULL COMMENT '面试时间',
  `interview_type` varchar(20) DEFAULT 'onsite' COMMENT '面试形式 onsite现场 phone电话 video视频',
  `interview_address` varchar(255) DEFAULT NULL COMMENT '面试地址',
  `interviewer_ids` varchar(255) DEFAULT NULL COMMENT '面试官ID(多个逗号分隔)',
  `inviter_id` bigint DEFAULT NULL COMMENT '邀约人ID',
  `inviter_name` varchar(50) DEFAULT NULL COMMENT '邀约人姓名(手输)',
  `contact_status` varchar(20) DEFAULT 'pending' COMMENT '联系状态 pending待联系 contacted已联系 confirmed已确认 cancelled已取消',
  `contact_time` datetime DEFAULT NULL COMMENT '联系时间',
  `contact_remark` varchar(500) DEFAULT NULL COMMENT '联系备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试邀约表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_interview_invite`
--

LOCK TABLES `hr_interview_invite` WRITE;
/*!40000 ALTER TABLE `hr_interview_invite` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_interview_invite` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_interview_record`
--

DROP TABLE IF EXISTS `hr_interview_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_interview_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `interview_round` int DEFAULT '1' COMMENT '面试轮次',
  `interview_time` datetime DEFAULT NULL COMMENT '面试时间',
  `interviewer_id` bigint DEFAULT NULL COMMENT '面试官ID',
  `interviewer_name` varchar(50) DEFAULT NULL COMMENT '面试官姓名',
  `professional_score` int DEFAULT NULL COMMENT '专业能力分(1-10)',
  `communication_score` int DEFAULT NULL COMMENT '沟通能力分(1-10)',
  `logic_score` int DEFAULT NULL COMMENT '逻辑思维分(1-10)',
  `attitude_score` int DEFAULT NULL COMMENT '工作态度分(1-10)',
  `overall_score` int DEFAULT NULL COMMENT '综合评分(1-10)',
  `evaluation` text COMMENT '面试评价',
  `result` varchar(20) DEFAULT 'pending' COMMENT '面试结果 pending待定 pass通过 fail不通过',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='面试记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_interview_record`
--

LOCK TABLES `hr_interview_record` WRITE;
/*!40000 ALTER TABLE `hr_interview_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_interview_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_inviter`
--

DROP TABLE IF EXISTS `hr_inviter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_inviter` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `inviter_name` varchar(50) NOT NULL COMMENT '邀约人姓名',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='邀约人表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_inviter`
--

LOCK TABLES `hr_inviter` WRITE;
/*!40000 ALTER TABLE `hr_inviter` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_inviter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_oa_config`
--

DROP TABLE IF EXISTS `hr_oa_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_oa_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `oa_name` varchar(50) DEFAULT NULL,
  `oa_code` varchar(50) DEFAULT NULL,
  `api_url` varchar(255) DEFAULT NULL,
  `api_key` varchar(100) DEFAULT NULL,
  `api_secret` varchar(255) DEFAULT NULL,
  `callback_url` varchar(255) DEFAULT NULL,
  `status` tinyint DEFAULT '1',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_oa_config`
--

LOCK TABLES `hr_oa_config` WRITE;
/*!40000 ALTER TABLE `hr_oa_config` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_oa_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_offer`
--

DROP TABLE IF EXISTS `hr_offer`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_offer` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `position_name` varchar(100) DEFAULT NULL COMMENT '岗位名称',
  `bank_name` varchar(100) DEFAULT NULL COMMENT '开户银行',
  `handler_name` varchar(50) DEFAULT NULL COMMENT '办理人',
  `handler_phone` varchar(20) DEFAULT NULL COMMENT '办理人电话',
  `handle_date` varchar(20) DEFAULT NULL COMMENT '办理日期',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='入职Offer表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_offer`
--

LOCK TABLES `hr_offer` WRITE;
/*!40000 ALTER TABLE `hr_offer` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_offer` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_onboarding`
--

DROP TABLE IF EXISTS `hr_onboarding`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_onboarding` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `candidate_id` bigint NOT NULL COMMENT '候选人ID',
  `emp_id` bigint DEFAULT NULL COMMENT '员工ID',
  `entry_date` date DEFAULT NULL COMMENT '实际入职日期',
  `id_card_check` tinyint DEFAULT '0' COMMENT '身份证已收 0否 1是',
  `edu_cert_check` tinyint DEFAULT '0' COMMENT '学历证书已收 0否 1是',
  `photo_check` tinyint DEFAULT '0' COMMENT '照片已收 0否 1是',
  `bank_card_check` tinyint DEFAULT '0' COMMENT '银行卡已收 0否 1是',
  `contract_signed` tinyint DEFAULT '0' COMMENT '合同已签 0否 1是',
  `equipment_issued` tinyint DEFAULT '0' COMMENT '设备已发 0否 1是',
  `account_created` tinyint DEFAULT '0' COMMENT '账号已开 0否 1是',
  `training_completed` tinyint DEFAULT '0' COMMENT '入职培训已完成 0否 1是',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending进行中 completed已完成',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_candidate_id` (`candidate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='入职办理表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_onboarding`
--

LOCK TABLES `hr_onboarding` WRITE;
/*!40000 ALTER TABLE `hr_onboarding` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_onboarding` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_performance`
--

DROP TABLE IF EXISTS `hr_performance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_performance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `period` varchar(20) NOT NULL COMMENT '考核周期 如2024-12',
  `position` varchar(100) DEFAULT NULL COMMENT '职务',
  `task_list` text COMMENT '工作任务清单JSON',
  `task_person` varchar(50) DEFAULT NULL COMMENT '任务人',
  `evaluator` varchar(50) DEFAULT NULL COMMENT '评价人',
  `total_score` decimal(5,2) DEFAULT NULL COMMENT '合计得分',
  `status` varchar(20) DEFAULT 'draft' COMMENT '状态 draft草稿 submitted已提交 completed已完成',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_period` (`emp_id`,`period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='履职考核表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_performance`
--

LOCK TABLES `hr_performance` WRITE;
/*!40000 ALTER TABLE `hr_performance` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_performance` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_recruit_source`
--

DROP TABLE IF EXISTS `hr_recruit_source`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_recruit_source` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `source_name` varchar(50) NOT NULL COMMENT '渠道名称',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='招聘渠道来源表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_recruit_source`
--

LOCK TABLES `hr_recruit_source` WRITE;
/*!40000 ALTER TABLE `hr_recruit_source` DISABLE KEYS */;
INSERT INTO `hr_recruit_source` VALUES (1,'官网',1,'2026-03-30 17:27:01'),(2,'BOSS直聘',2,'2026-03-30 17:27:01'),(3,'智联招聘',3,'2026-03-30 17:27:01'),(4,'前程无忧',4,'2026-03-30 17:27:01'),(5,'内部推荐',5,'2026-03-30 17:27:01'),(6,'猎头',6,'2026-03-30 17:27:01');
/*!40000 ALTER TABLE `hr_recruit_source` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_regularization`
--

DROP TABLE IF EXISTS `hr_regularization`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_regularization` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `probation_start` date DEFAULT NULL COMMENT '试用期开始',
  `probation_end` date DEFAULT NULL COMMENT '试用期结束',
  `apply_date` date DEFAULT NULL COMMENT '申请日期',
  `self_evaluation` text COMMENT '自我评价',
  `leader_evaluation` text COMMENT '领导评价',
  `leader_id` bigint DEFAULT NULL COMMENT '领导ID',
  `hr_opinion` text COMMENT 'HR意见',
  `result` varchar(20) DEFAULT 'pending' COMMENT '结果 pending待审批 approved已通过 rejected已拒绝 extended延期',
  `extend_months` int DEFAULT NULL COMMENT '延期月数',
  `regular_date` date DEFAULT NULL COMMENT '转正日期',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='转正办理表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_regularization`
--

LOCK TABLES `hr_regularization` WRITE;
/*!40000 ALTER TABLE `hr_regularization` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_regularization` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_resignation`
--

DROP TABLE IF EXISTS `hr_resignation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_resignation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `apply_date` date DEFAULT NULL COMMENT '申请日期',
  `resign_type` varchar(20) DEFAULT 'voluntary' COMMENT '离职类型 voluntary主动 involuntary被动 retire退休 contract合同到期',
  `resign_reason` text COMMENT '离职原因',
  `last_work_date` date DEFAULT NULL COMMENT '最后工作日',
  `handover_to` bigint DEFAULT NULL COMMENT '工作交接人ID',
  `handover_status` tinyint DEFAULT '0' COMMENT '工作交接完成 0否 1是',
  `equipment_returned` tinyint DEFAULT '0' COMMENT '设备已归还 0否 1是',
  `account_disabled` tinyint DEFAULT '0' COMMENT '账号已停用 0否 1是',
  `salary_settled` tinyint DEFAULT '0' COMMENT '薪资已结算 0否 1是',
  `certificate_issued` tinyint DEFAULT '0' COMMENT '离职证明已开 0否 1是',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending进行中 completed已完成',
  `remark` text COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_emp_id` (`emp_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='离职办理表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_resignation`
--

LOCK TABLES `hr_resignation` WRITE;
/*!40000 ALTER TABLE `hr_resignation` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_resignation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_salary`
--

DROP TABLE IF EXISTS `hr_salary`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_salary` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `month` varchar(10) NOT NULL COMMENT '薪资月份 如2024-12',
  `base_salary` decimal(10,2) DEFAULT '0.00' COMMENT '基本工资',
  `position_salary` decimal(10,2) DEFAULT '0.00' COMMENT '岗位工资',
  `performance_salary` decimal(10,2) DEFAULT '0.00' COMMENT '绩效工资',
  `overtime_pay` decimal(10,2) DEFAULT '0.00' COMMENT '加班费',
  `bonus` decimal(10,2) DEFAULT '0.00' COMMENT '奖金',
  `allowance` decimal(10,2) DEFAULT '0.00' COMMENT '补贴',
  `social_insurance` decimal(10,2) DEFAULT '0.00' COMMENT '社保扣款',
  `housing_fund` decimal(10,2) DEFAULT '0.00' COMMENT '公积金扣款',
  `tax` decimal(10,2) DEFAULT '0.00' COMMENT '个税',
  `other_deduction` decimal(10,2) DEFAULT '0.00' COMMENT '其他扣款',
  `net_salary` decimal(10,2) DEFAULT '0.00' COMMENT '实发工资',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_month` (`emp_id`,`month`),
  KEY `idx_month` (`month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪酬福利表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_salary`
--

LOCK TABLES `hr_salary` WRITE;
/*!40000 ALTER TABLE `hr_salary` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_salary` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_schedule`
--

DROP TABLE IF EXISTS `hr_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `emp_id` bigint NOT NULL COMMENT '员工ID',
  `schedule_date` date NOT NULL COMMENT '排班日期',
  `shift_id` bigint DEFAULT NULL COMMENT '班次ID',
  `is_rest` tinyint DEFAULT '0' COMMENT '是否休息 0否 1是',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_date` (`emp_id`,`schedule_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤排班表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_schedule`
--

LOCK TABLES `hr_schedule` WRITE;
/*!40000 ALTER TABLE `hr_schedule` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_schedule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_shift`
--

DROP TABLE IF EXISTS `hr_shift`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_shift` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `shift_name` varchar(50) NOT NULL COMMENT '班次名称',
  `shift_code` varchar(20) NOT NULL COMMENT '班次编码',
  `start_time` time NOT NULL COMMENT '上班时间',
  `end_time` time NOT NULL COMMENT '下班时间',
  `late_minutes` int DEFAULT '0' COMMENT '迟到容忍分钟',
  `early_minutes` int DEFAULT '0' COMMENT '早退容忍分钟',
  `work_hours` decimal(4,2) DEFAULT NULL COMMENT '工作时长',
  `status` tinyint DEFAULT '1',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='班次表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_shift`
--

LOCK TABLES `hr_shift` WRITE;
/*!40000 ALTER TABLE `hr_shift` DISABLE KEYS */;
INSERT INTO `hr_shift` VALUES (1,'标准班','STANDARD','09:00:00','18:00:00',15,0,8.00,1,'2026-03-30 17:27:02'),(2,'早班','MORNING','07:00:00','15:00:00',10,0,8.00,1,'2026-03-30 17:27:02'),(3,'晚班','EVENING','15:00:00','23:00:00',10,0,8.00,1,'2026-03-30 17:27:02');
/*!40000 ALTER TABLE `hr_shift` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_template`
--

DROP TABLE IF EXISTS `hr_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_template` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `step_code` varchar(50) NOT NULL COMMENT '步骤代码',
  `step_name` varchar(100) DEFAULT NULL COMMENT '步骤名称',
  `template_name` varchar(255) DEFAULT NULL COMMENT '模板文件名',
  `template_path` varchar(500) DEFAULT NULL COMMENT '模板存储路径',
  `file_type` varchar(20) DEFAULT NULL COMMENT '文件类型: docx, xlsx',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_step_code` (`step_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='招聘模板管理表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_template`
--

LOCK TABLES `hr_template` WRITE;
/*!40000 ALTER TABLE `hr_template` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_template` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_workflow_def`
--

DROP TABLE IF EXISTS `hr_workflow_def`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_workflow_def` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `workflow_name` varchar(100) NOT NULL COMMENT '流程名称',
  `workflow_type` varchar(50) NOT NULL COMMENT '流程类型 entry入职 leave离职 transfer调岗 regular转正',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `status` tinyint DEFAULT '1' COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='流程定义表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_workflow_def`
--

LOCK TABLES `hr_workflow_def` WRITE;
/*!40000 ALTER TABLE `hr_workflow_def` DISABLE KEYS */;
INSERT INTO `hr_workflow_def` VALUES (1,'入职流程','entry','新员工入职审批流程',1,'2026-03-30 17:27:02'),(2,'离职流程','leave','员工离职审批流程',1,'2026-03-30 17:27:02'),(3,'转正流程','regular','试用期转正审批流程',1,'2026-03-30 17:27:02'),(4,'调岗流程','transfer','员工调岗审批流程',1,'2026-03-30 17:27:02');
/*!40000 ALTER TABLE `hr_workflow_def` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_workflow_instance`
--

DROP TABLE IF EXISTS `hr_workflow_instance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_workflow_instance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `workflow_def_id` bigint NOT NULL COMMENT '流程定义ID',
  `title` varchar(200) NOT NULL COMMENT '流程标题',
  `applicant_id` bigint NOT NULL COMMENT '申请人ID',
  `target_emp_id` bigint DEFAULT NULL COMMENT '目标员工ID',
  `status` varchar(20) DEFAULT 'pending' COMMENT '状态 pending待审批 approved已通过 rejected已拒绝',
  `form_data` json DEFAULT NULL COMMENT '表单数据',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_applicant` (`applicant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='流程实例表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_workflow_instance`
--

LOCK TABLES `hr_workflow_instance` WRITE;
/*!40000 ALTER TABLE `hr_workflow_instance` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_workflow_instance` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hr_workflow_record`
--

DROP TABLE IF EXISTS `hr_workflow_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hr_workflow_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `instance_id` bigint NOT NULL COMMENT '流程实例ID',
  `approver_id` bigint NOT NULL COMMENT '审批人ID',
  `action` varchar(20) NOT NULL COMMENT '操作 approve通过 reject拒绝',
  `comment` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_instance` (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='流程审批记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hr_workflow_record`
--

LOCK TABLES `hr_workflow_record` WRITE;
/*!40000 ALTER TABLE `hr_workflow_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `hr_workflow_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ile_tag`
--

DROP TABLE IF EXISTS `ile_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ile_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ame` varchar(100) NOT NULL COMMENT 'æ ‡ç­¾åç§°',
  `color` varchar(20) DEFAULT '#409eff' COMMENT 'æ ‡ç­¾é¢œè‰²',
  `creator_id` bigint DEFAULT NULL COMMENT 'åˆ›å»ºè€…ID',
  `use_count` int DEFAULT '0' COMMENT 'ä½¿ç”¨æ¬¡æ•°',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`ame`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æ–‡ä»¶æ ‡ç­¾è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ile_tag`
--

LOCK TABLES `ile_tag` WRITE;
/*!40000 ALTER TABLE `ile_tag` DISABLE KEYS */;
/*!40000 ALTER TABLE `ile_tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_config`
--

DROP TABLE IF EXISTS `sys_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_group` varchar(50) NOT NULL,
  `config_key` varchar(100) NOT NULL,
  `config_value` text,
  `value_type` varchar(20) DEFAULT 'string',
  `description` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key` (`config_key`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_config`
--

LOCK TABLES `sys_config` WRITE;
/*!40000 ALTER TABLE `sys_config` DISABLE KEYS */;
INSERT INTO `sys_config` VALUES (1,'oa_integration','oa_api_url','https://oa.ahzhongheng.com/api','string',NULL,NULL,NULL),(2,'oa_integration','oa_api_key','HcK1CjLOG990_TDGgToXY7t0qOFe3mcA','string',NULL,NULL,NULL),(3,'oa_integration','oa_api_secret','GaPo7sJoO1UK3DzVH-nvXzUWEfwD6RYqOLlUim7GXMM','string',NULL,NULL,NULL),(4,'oa_integration','oa_callback_url','','string',NULL,NULL,NULL),(5,'oa_integration','oa_auth_enabled','true','string',NULL,NULL,NULL),(6,'workflow','file_approval_workflow','','string',NULL,NULL,NULL),(7,'workflow','workflow_enabled','true','string',NULL,NULL,NULL);
/*!40000 ALTER TABLE `sys_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dept`
--

DROP TABLE IF EXISTS `sys_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dept` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门ID',
  `dept_name` varchar(100) NOT NULL COMMENT '部门名称',
  `parent_id` bigint DEFAULT '0' COMMENT '父部门ID',
  `sort` int DEFAULT '0' COMMENT '排序',
  `leader` varchar(50) DEFAULT NULL COMMENT '负责人',
  `phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `status` tinyint DEFAULT '1' COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dept`
--

LOCK TABLES `sys_dept` WRITE;
/*!40000 ALTER TABLE `sys_dept` DISABLE KEYS */;
INSERT INTO `sys_dept` VALUES (1,'总公司',0,1,'张总',NULL,1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(2,'人力资源部',1,1,'李经理',NULL,1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(3,'行政部',1,2,'王经理',NULL,1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(4,'技术部',1,3,'赵经理',NULL,1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(5,'市场部',1,4,'刘经理',NULL,1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(6,'财务部',1,5,'陈经理',NULL,1,'2026-03-30 17:27:02','2026-03-30 17:27:02');
/*!40000 ALTER TABLE `sys_dept` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_menu`
--

DROP TABLE IF EXISTS `sys_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `path` varchar(200) DEFAULT NULL COMMENT '路由路径',
  `component` varchar(200) DEFAULT NULL COMMENT '组件路径',
  `icon` varchar(100) DEFAULT NULL COMMENT '图标',
  `sort` int DEFAULT '0' COMMENT '排序',
  `menu_type` char(1) DEFAULT 'M' COMMENT '类型 M目录 C菜单 F按钮',
  `visible` tinyint DEFAULT '1' COMMENT '是否可见',
  `perms` varchar(100) DEFAULT NULL COMMENT '权限标识',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=645 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜单权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_menu`
--

LOCK TABLES `sys_menu` WRITE;
/*!40000 ALTER TABLE `sys_menu` DISABLE KEYS */;
INSERT INTO `sys_menu` VALUES (1,'首页',0,'/dashboard','Dashboard','HomeFilled',1,'C',1,NULL,'2026-03-30 17:41:02'),(2,'文件管理',0,'/files',NULL,'FolderOpened',2,'M',1,NULL,'2026-03-30 17:41:02'),(6,'系统管理',0,'/system',NULL,'Setting',3,'M',1,NULL,'2026-03-30 17:41:02'),(21,'我的文件',2,'/files/my','files/FileManager','Folder',1,'C',1,'files:my:list','2026-03-30 17:41:02'),(22,'共享给我',2,'/files/shared','files/FileManager','Share',2,'C',1,'files:shared:list','2026-03-30 17:41:02'),(23,'部门文件',2,'/files/dept','files/FileManager','OfficeBuilding',3,'C',1,'files:dept:list','2026-03-30 17:41:02'),(24,'公司文件',2,'/files/company','files/FileManager','Files',4,'C',1,'files:company:list','2026-03-30 17:41:02'),(25,'最近访问',2,'/files/recent','files/FileManager','Clock',5,'C',1,'files:recent:list','2026-03-30 17:41:02'),(26,'我的收藏',2,'/files/favorites','files/FileManager','Star',6,'C',1,'files:favorites:list','2026-03-30 17:41:02'),(27,'回收站',2,'/files/trash','files/FileManager','Delete',7,'C',1,'files:trash:list','2026-03-30 17:41:02'),(61,'用户管理',6,'/system/user','system/User','User',1,'C',1,'system:user:list','2026-03-30 17:41:02'),(62,'角色管理',6,'/system/role','system/Role','UserFilled',2,'C',1,'system:role:list','2026-03-30 17:41:02'),(63,'部门管理',6,'/system/dept','system/Dept','OfficeBuilding',3,'C',1,'system:dept:list','2026-03-30 17:41:02'),(64,'菜单管理',6,'/system/menu','system/Menu','Menu',4,'C',1,'system:menu:list','2026-03-30 17:41:02'),(65,'岗位管理',6,'/system/position','system/Position','Coordinate',5,'C',1,'system:position:list','2026-03-30 17:41:02'),(66,'OA流程配置',6,'/system/config','system/Config','Tools',6,'C',1,'system:config:list','2026-03-30 17:41:02'),(211,'文件上传',21,'',NULL,NULL,1,'F',1,'files:upload','2026-03-30 17:41:02'),(212,'文件下载',21,'',NULL,NULL,2,'F',1,'files:download','2026-03-30 17:41:02'),(213,'文件删除',21,'',NULL,NULL,3,'F',1,'files:delete','2026-03-30 17:41:02'),(214,'文件分享',21,'',NULL,NULL,4,'F',1,'files:share','2026-03-30 17:41:02'),(215,'权限管理',21,'',NULL,NULL,5,'F',1,'files:permission','2026-03-30 17:41:02'),(611,'用户新增',61,'',NULL,NULL,1,'F',1,'system:user:add','2026-03-30 17:41:02'),(612,'用户编辑',61,'',NULL,NULL,2,'F',1,'system:user:edit','2026-03-30 17:41:02'),(613,'用户删除',61,'',NULL,NULL,3,'F',1,'system:user:delete','2026-03-30 17:41:02'),(621,'角色新增',62,'',NULL,NULL,1,'F',1,'system:role:add','2026-03-30 17:41:02'),(622,'角色编辑',62,'',NULL,NULL,2,'F',1,'system:role:edit','2026-03-30 17:41:02'),(623,'角色删除',62,'',NULL,NULL,3,'F',1,'system:role:delete','2026-03-30 17:41:02'),(624,'角色权限',62,'',NULL,NULL,4,'F',1,'system:role:permission','2026-03-30 17:41:02'),(631,'部门新增',63,'',NULL,NULL,1,'F',1,'system:dept:add','2026-03-30 17:41:02'),(632,'部门编辑',63,'',NULL,NULL,2,'F',1,'system:dept:edit','2026-03-30 17:41:02'),(633,'部门删除',63,'',NULL,NULL,3,'F',1,'system:dept:delete','2026-03-30 17:41:02'),(641,'菜单新增',64,'',NULL,NULL,1,'F',1,'system:menu:add','2026-03-30 17:41:02'),(642,'菜单编辑',64,'',NULL,NULL,2,'F',1,'system:menu:edit','2026-03-30 17:41:02'),(643,'菜单删除',64,'',NULL,NULL,3,'F',1,'system:menu:delete','2026-03-30 17:41:02'),(644,'审计日志',6,'/system/audit','system/AuditLog','Document',7,'C',1,'files:audit:list','2026-04-01 15:58:56');
/*!40000 ALTER TABLE `sys_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_position`
--

DROP TABLE IF EXISTS `sys_position`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_position` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
  `position_name` varchar(100) NOT NULL COMMENT '岗位名称',
  `position_code` varchar(50) DEFAULT NULL COMMENT '岗位编码',
  `project_id` bigint DEFAULT NULL COMMENT '项目ID(一级部门)',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门ID',
  `position_level` varchar(50) DEFAULT NULL COMMENT '岗位级别',
  `status` tinyint DEFAULT '1' COMMENT '状态 0禁用 1启用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='岗位表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_position`
--

LOCK TABLES `sys_position` WRITE;
/*!40000 ALTER TABLE `sys_position` DISABLE KEYS */;
INSERT INTO `sys_position` VALUES (1,'总经理','GM',NULL,1,'高层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(2,'副总经理','DGM',NULL,1,'高层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(3,'人力资源总监','HRD',NULL,2,'中层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(4,'HR专员','HR',NULL,2,'基层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(5,'技术总监','CTO',NULL,4,'中层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(6,'高级工程师','SE',NULL,4,'基层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(7,'工程师','DEV',NULL,4,'基层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(8,'财务经理','FM',NULL,3,'中层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(9,'会计','ACC',NULL,3,'基层',1,NULL,'2026-03-30 17:27:02','2026-03-30 17:27:02');
/*!40000 ALTER TABLE `sys_position` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `status` tinyint DEFAULT '1' COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` VALUES (1,'超级管理员','admin','拥有所有权限',1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(2,'人事专员','hr','人力资源管理权限',1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(3,'行政专员','admin_staff','行政管理权限',1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(4,'部门经理','manager','部门管理权限',1,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(5,'普通员工','employee','基本权限',1,'2026-03-30 17:27:02','2026-03-30 17:27:02');
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_menu`
--

DROP TABLE IF EXISTS `sys_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色菜单关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_menu`
--

LOCK TABLES `sys_role_menu` WRITE;
/*!40000 ALTER TABLE `sys_role_menu` DISABLE KEYS */;
INSERT INTO `sys_role_menu` VALUES (1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,21),(1,31),(1,32),(1,33),(1,34),(1,35),(1,41),(1,42),(1,43),(1,44),(1,51),(1,52),(1,61),(1,62),(1,63),(1,64),(1,65),(1,611),(1,612),(1,613),(1,621),(1,622),(1,623),(1,624),(1,631),(1,632),(1,633),(1,641),(1,642),(1,643),(2,1),(2,3),(2,31),(2,32),(2,33),(2,34),(2,35),(5,1),(5,2),(5,21),(5,22),(5,23),(5,24),(5,25),(5,26),(5,27),(5,211),(5,212),(5,213),(5,214),(5,215);
/*!40000 ALTER TABLE `sys_role_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT '密码',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `status` tinyint DEFAULT '1' COMMENT '状态 0禁用 1启用',
  `role_id` bigint DEFAULT NULL COMMENT '角色ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `oa_user_id` bigint DEFAULT NULL COMMENT 'OAç³»ç»Ÿç”¨æˆ·ID',
  `oa_dept_id` bigint DEFAULT NULL COMMENT 'OAç³»ç»Ÿéƒ¨é—¨ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'admin','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi','系统管理员',NULL,NULL,NULL,1,1,1,'2026-03-30 17:27:02','2026-03-30 17:27:02',1,11),(2,'hr001','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi','人事专员',NULL,NULL,NULL,2,1,2,'2026-03-30 17:27:02','2026-03-30 17:27:02',NULL,NULL),(3,'user','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi','普通用户',NULL,NULL,NULL,4,1,5,'2026-03-30 17:27:02','2026-03-30 17:27:02',NULL,NULL),(4,'zhangsan','$2a$10$97HwfOfcahToLZrIkOwFc.V0pp6pmaVZiMHods3TtxpffGiOGI9ZW','张三',NULL,NULL,NULL,NULL,1,5,NULL,NULL,297,11),(5,'xujintao','$2a$10$5uSrAW45YMuOkX7/85J4AuOLGvdaiX31GVnQoeVJyBecFfpjFap8u','许锦涛','/minio/zhongheng/avatar/2026/03/06/1772759360369_scaled_1000006289.jpg',NULL,NULL,NULL,1,5,NULL,NULL,212,11);
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_course`
--

DROP TABLE IF EXISTS `train_course`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_course` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `course_name` varchar(200) NOT NULL COMMENT '课程名称',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `cover_url` varchar(255) DEFAULT NULL COMMENT '封面图片',
  `description` text COMMENT '课程简介',
  `teacher_id` bigint DEFAULT NULL COMMENT '讲师ID',
  `duration` int DEFAULT '0' COMMENT '课程时长(分钟)',
  `credit` int DEFAULT '0' COMMENT '学分',
  `is_required` tinyint DEFAULT '0' COMMENT '是否必修 0否 1是',
  `status` tinyint DEFAULT '1' COMMENT '状态 0下架 1上架',
  `view_count` int DEFAULT '0' COMMENT '浏览次数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_course`
--

LOCK TABLES `train_course` WRITE;
/*!40000 ALTER TABLE `train_course` DISABLE KEYS */;
INSERT INTO `train_course` VALUES (1,'新员工入职培训',1,NULL,'公司文化、规章制度、办公系统使用等',NULL,120,5,1,1,0,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(2,'Java开发基础',2,NULL,'Java语言基础、面向对象编程',NULL,480,10,0,1,0,'2026-03-30 17:27:02','2026-03-30 17:27:02'),(3,'项目管理实践',3,NULL,'PMP项目管理知识体系',NULL,360,8,0,1,0,'2026-03-30 17:27:02','2026-03-30 17:27:02');
/*!40000 ALTER TABLE `train_course` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_course_category`
--

DROP TABLE IF EXISTS `train_course_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_course_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_name` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id` bigint DEFAULT '0' COMMENT '父分类ID',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程分类表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_course_category`
--

LOCK TABLES `train_course_category` WRITE;
/*!40000 ALTER TABLE `train_course_category` DISABLE KEYS */;
INSERT INTO `train_course_category` VALUES (1,'入职培训',0,1,'2026-03-30 17:27:02'),(2,'专业技能',0,2,'2026-03-30 17:27:02'),(3,'管理能力',0,3,'2026-03-30 17:27:02'),(4,'企业文化',0,4,'2026-03-30 17:27:02');
/*!40000 ALTER TABLE `train_course_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_course_chapter`
--

DROP TABLE IF EXISTS `train_course_chapter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_course_chapter` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `chapter_name` varchar(200) NOT NULL COMMENT '章节名称',
  `sort` int DEFAULT '0' COMMENT '排序',
  `video_url` varchar(255) DEFAULT NULL COMMENT '视频URL',
  `doc_url` varchar(255) DEFAULT NULL COMMENT '文档URL',
  `duration` int DEFAULT '0' COMMENT '时长(分钟)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_course_id` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程章节表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_course_chapter`
--

LOCK TABLES `train_course_chapter` WRITE;
/*!40000 ALTER TABLE `train_course_chapter` DISABLE KEYS */;
/*!40000 ALTER TABLE `train_course_chapter` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_exam_paper`
--

DROP TABLE IF EXISTS `train_exam_paper`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_exam_paper` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `paper_name` varchar(200) NOT NULL COMMENT '试卷名称',
  `course_id` bigint DEFAULT NULL COMMENT '关联课程ID',
  `total_score` int DEFAULT '100' COMMENT '总分',
  `pass_score` int DEFAULT '60' COMMENT '及格分',
  `duration` int DEFAULT '60' COMMENT '考试时长(分钟)',
  `question_count` int DEFAULT '0' COMMENT '题目数量',
  `exam_type` varchar(20) DEFAULT 'exam' COMMENT '类型 exam考试 practice练习',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `status` tinyint DEFAULT '1' COMMENT '状态 0禁用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='试卷表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_exam_paper`
--

LOCK TABLES `train_exam_paper` WRITE;
/*!40000 ALTER TABLE `train_exam_paper` DISABLE KEYS */;
/*!40000 ALTER TABLE `train_exam_paper` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_exam_record`
--

DROP TABLE IF EXISTS `train_exam_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_exam_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `paper_id` bigint NOT NULL COMMENT '试卷ID',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `submit_time` datetime DEFAULT NULL COMMENT '提交时间',
  `score` int DEFAULT NULL COMMENT '得分',
  `is_pass` tinyint DEFAULT NULL COMMENT '是否及格',
  `status` varchar(20) DEFAULT 'doing' COMMENT '状态 doing进行中 submitted已提交 graded已阅卷',
  `answers` json DEFAULT NULL COMMENT '答案(JSON格式)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_paper` (`user_id`,`paper_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考试记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_exam_record`
--

LOCK TABLES `train_exam_record` WRITE;
/*!40000 ALTER TABLE `train_exam_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `train_exam_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_learn_record`
--

DROP TABLE IF EXISTS `train_learn_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_learn_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `chapter_id` bigint DEFAULT NULL COMMENT '当前章节ID',
  `progress` int DEFAULT '0' COMMENT '进度百分比',
  `learn_time` int DEFAULT '0' COMMENT '学习时长(分钟)',
  `is_completed` tinyint DEFAULT '0' COMMENT '是否完成',
  `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_course` (`user_id`,`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_learn_record`
--

LOCK TABLES `train_learn_record` WRITE;
/*!40000 ALTER TABLE `train_learn_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `train_learn_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_paper_question`
--

DROP TABLE IF EXISTS `train_paper_question`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_paper_question` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `paper_id` bigint NOT NULL COMMENT '试卷ID',
  `question_id` bigint NOT NULL COMMENT '题目ID',
  `sort` int DEFAULT '0' COMMENT '排序',
  `score` int DEFAULT NULL COMMENT '分值(覆盖题目默认分值)',
  PRIMARY KEY (`id`),
  KEY `idx_paper_id` (`paper_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='试卷题目关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_paper_question`
--

LOCK TABLES `train_paper_question` WRITE;
/*!40000 ALTER TABLE `train_paper_question` DISABLE KEYS */;
/*!40000 ALTER TABLE `train_paper_question` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `train_question`
--

DROP TABLE IF EXISTS `train_question`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `train_question` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `question_type` varchar(20) NOT NULL COMMENT '题型 single单选 multi多选 judge判断 fill填空 essay简答',
  `content` text NOT NULL COMMENT '题目内容',
  `options` json DEFAULT NULL COMMENT '选项(JSON格式)',
  `answer` text COMMENT '答案',
  `analysis` text COMMENT '解析',
  `score` int DEFAULT '5' COMMENT '分值',
  `difficulty` tinyint DEFAULT '1' COMMENT '难度 1简单 2中等 3困难',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='题目表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `train_question`
--

LOCK TABLES `train_question` WRITE;
/*!40000 ALTER TABLE `train_question` DISABLE KEYS */;
/*!40000 ALTER TABLE `train_question` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-04-02 17:11:21
