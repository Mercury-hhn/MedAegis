-- MySQL dump 10.13  Distrib 8.0.42, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: health_test
-- ------------------------------------------------------
-- Server version	8.0.42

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
-- Current Database: `health_test`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `health_test` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `health_test`;

--
-- Table structure for table `t_address`
--

DROP TABLE IF EXISTS `t_address`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_address` (
  `id` int NOT NULL AUTO_INCREMENT,
  `addressName` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '机构名称',
  `telephone` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `lngAndLat` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '经纬度',
  `img` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '图片',
  `map` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `detailaddress` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '详细地址',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_address`
--

LOCK TABLES `t_address` WRITE;
/*!40000 ALTER TABLE `t_address` DISABLE KEYS */;
INSERT INTO `t_address` VALUES (12,'成都街道卫生处','123456','','076fe26f-0670-47bd-a4ba-ea15e92bd87f5.jpg',NULL,'四川省成都市武侯区'),(13,'成都东方医院','0551574574746','117.307496,31.922974','6c459225-791b-4b42-9057-b101ef6555d19.jpg',NULL,'四川省成都市龙泉驿区'),(15,'四川师范大学校医院','1652653','104.07274727,30.57899372','d7794947-4209-4be0-be4a-4962f04f23b49.jpg',NULL,'四川省成都市武侯区');
/*!40000 ALTER TABLE `t_address` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_ai_call_log`
--

DROP TABLE IF EXISTS `t_ai_call_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_ai_call_log` (
  `id` int NOT NULL AUTO_INCREMENT,
  `scene` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'HEALTH_CHAT/FOLLOWUP_SCRIPT/DOCTOR_SCHEDULE',
  `template_code` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '提示词模板编码',
  `model` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'deepseek-chat' COMMENT '模型',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'SUCCESS/FAILED/BLOCKED',
  `blocked` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否拦截',
  `masked` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否脱敏',
  `duration_ms` int NOT NULL DEFAULT '0' COMMENT '耗时ms',
  `request_chars` int NOT NULL DEFAULT '0' COMMENT '请求文本长度',
  `response_chars` int NOT NULL DEFAULT '0' COMMENT '响应文本长度',
  `request_text` text CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci COMMENT '请求文本（已脱敏/截断）',
  `response_text` text CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci COMMENT '响应文本（截断）',
  `error_message` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '错误信息',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_ai_scene_time` (`scene`,`created_time`) USING BTREE,
  KEY `idx_ai_status_time` (`status`,`created_time`) USING BTREE,
  KEY `idx_ai_tpl_time` (`template_code`,`created_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_ai_call_log`
--

LOCK TABLES `t_ai_call_log` WRITE;
/*!40000 ALTER TABLE `t_ai_call_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_ai_call_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_checkgroup`
--

DROP TABLE IF EXISTS `t_checkgroup`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_checkgroup` (
  `id` int NOT NULL AUTO_INCREMENT,
  `code` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `name` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `helpCode` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sex` char(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `remark` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `attention` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_checkgroup`
--

LOCK TABLES `t_checkgroup` WRITE;
/*!40000 ALTER TABLE `t_checkgroup` DISABLE KEYS */;
INSERT INTO `t_checkgroup` VALUES (5,'0001','一般检查','YBJC','0','一般检查','无'),(6,'0002','视力色觉','SLSJ','0','视力色觉','无'),(7,'0003','血常规','XCG','0','血常规','无'),(9,'0005','肝功三项','GGSX','0','肝功三项','无'),(10,'0006','肾功三项','NGSX','0','肾功三项','无'),(11,'0007','血脂四项','XZSX','0','血脂四项','无');
/*!40000 ALTER TABLE `t_checkgroup` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_checkgroup_checkitem`
--

DROP TABLE IF EXISTS `t_checkgroup_checkitem`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_checkgroup_checkitem` (
  `checkgroup_id` int NOT NULL DEFAULT '0',
  `checkitem_id` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`checkgroup_id`,`checkitem_id`) USING BTREE,
  KEY `item_id` (`checkitem_id`) USING BTREE,
  CONSTRAINT `t_checkgroup_checkitem_ibfk_1` FOREIGN KEY (`checkgroup_id`) REFERENCES `t_checkgroup` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_checkgroup_checkitem_ibfk_2` FOREIGN KEY (`checkitem_id`) REFERENCES `t_checkitem` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_checkgroup_checkitem`
--

LOCK TABLES `t_checkgroup_checkitem` WRITE;
/*!40000 ALTER TABLE `t_checkgroup_checkitem` DISABLE KEYS */;
INSERT INTO `t_checkgroup_checkitem` VALUES (6,46),(6,55);
/*!40000 ALTER TABLE `t_checkgroup_checkitem` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_checkitem`
--

DROP TABLE IF EXISTS `t_checkitem`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_checkitem` (
  `id` int NOT NULL AUTO_INCREMENT,
  `code` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `name` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sex` char(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `age` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `price` float DEFAULT NULL,
  `type` char(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '查检项类型,分为检查和检验两种',
  `attention` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `remark` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `unit` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '单位',
  `refMin` float DEFAULT NULL COMMENT '参考范围最小值',
  `refMax` float DEFAULT NULL COMMENT '参考范围最大值',
  `valueType` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'NUM' COMMENT '值类型 NUM/TEXT',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=67 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_checkitem`
--

LOCK TABLES `t_checkitem` WRITE;
/*!40000 ALTER TABLE `t_checkitem` DISABLE KEYS */;
INSERT INTO `t_checkitem` VALUES (46,'0019','血小板计数','0','0-100',10,'2',NULL,'血小板计数','10^9/L',100,300,'NUM'),(55,'0028','红细胞分布宽度-标准差','0','0-100',9,'2','{}','红细胞分布宽度-标准差','fL',37,54,'NUM'),(57,'2','2',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM'),(58,'3','3',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM'),(59,'4','4',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM'),(60,'5','5',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM'),(61,'6','6',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM'),(62,'7','7',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM'),(64,'11','11',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'NUM');
/*!40000 ALTER TABLE `t_checkitem` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_consult_message`
--

DROP TABLE IF EXISTS `t_consult_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_consult_message` (
  `id` int NOT NULL AUTO_INCREMENT,
  `session_id` int NOT NULL COMMENT '会话ID',
  `sender_role` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '发送角色 MEMBER/MANAGER/ADMIN',
  `sender_id` int DEFAULT NULL COMMENT '发送人ID',
  `sender_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '发送人名称',
  `content` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '消息内容',
  `is_read` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已读 0否 1是',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_consult_msg_session` (`session_id`) USING BTREE,
  KEY `idx_consult_msg_time` (`created_time`) USING BTREE,
  CONSTRAINT `fk_consult_message_session` FOREIGN KEY (`session_id`) REFERENCES `t_consult_session` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_consult_message`
--

LOCK TABLES `t_consult_message` WRITE;
/*!40000 ALTER TABLE `t_consult_message` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_consult_message` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_consult_session`
--

DROP TABLE IF EXISTS `t_consult_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_consult_session` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `manager_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '管理员' COMMENT '健康管理师/管理员',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'OPEN' COMMENT '会话状态 OPEN/CLOSED',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `last_msg_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '最后消息时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_consult_member` (`member_id`) USING BTREE,
  KEY `idx_consult_manager` (`manager_name`) USING BTREE,
  KEY `idx_consult_status` (`status`) USING BTREE,
  CONSTRAINT `fk_consult_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_consult_session`
--

LOCK TABLES `t_consult_session` WRITE;
/*!40000 ALTER TABLE `t_consult_session` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_consult_session` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_department`
--

DROP TABLE IF EXISTS `t_department`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_department` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '科室名称',
  `remark` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_department_name` (`name`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_department`
--

LOCK TABLES `t_department` WRITE;
/*!40000 ALTER TABLE `t_department` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_department` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_doctor`
--

DROP TABLE IF EXISTS `t_doctor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_doctor` (
  `id` int NOT NULL AUTO_INCREMENT,
  `department_id` int NOT NULL COMMENT '科室ID',
  `name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '医生姓名',
  `title` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '职称',
  `phone` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '联系方式',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_doctor_dept` (`department_id`) USING BTREE,
  KEY `idx_doctor_name` (`name`) USING BTREE,
  CONSTRAINT `fk_doctor_department` FOREIGN KEY (`department_id`) REFERENCES `t_department` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_doctor`
--

LOCK TABLES `t_doctor` WRITE;
/*!40000 ALTER TABLE `t_doctor` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_doctor` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_doctor_schedule`
--

DROP TABLE IF EXISTS `t_doctor_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_doctor_schedule` (
  `id` int NOT NULL AUTO_INCREMENT,
  `department_id` int NOT NULL COMMENT '科室ID',
  `doctor_id` int NOT NULL COMMENT '医生ID',
  `schedule_date` date NOT NULL COMMENT '排班日期',
  `slot` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '时段（上午/下午/夜间等）',
  `capacity` int DEFAULT '0' COMMENT '容量（可选）',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_schedule` (`department_id`,`doctor_id`,`schedule_date`,`slot`) USING BTREE,
  KEY `idx_schedule_dept_date` (`department_id`,`schedule_date`) USING BTREE,
  KEY `idx_schedule_doctor_date` (`doctor_id`,`schedule_date`) USING BTREE,
  CONSTRAINT `fk_schedule_department` FOREIGN KEY (`department_id`) REFERENCES `t_department` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_schedule_doctor` FOREIGN KEY (`doctor_id`) REFERENCES `t_doctor` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_doctor_schedule`
--

LOCK TABLES `t_doctor_schedule` WRITE;
/*!40000 ALTER TABLE `t_doctor_schedule` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_doctor_schedule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_followup_record`
--

DROP TABLE IF EXISTS `t_followup_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_followup_record` (
  `id` int NOT NULL AUTO_INCREMENT,
  `task_id` int NOT NULL COMMENT '任务ID',
  `member_id` int NOT NULL COMMENT '会员ID',
  `manager_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '管理员' COMMENT '随访人',
  `record_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '随访时间',
  `result_score` int DEFAULT NULL COMMENT '结果评分(0-100)',
  `result_level` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '结果等级',
  `note` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '随访记录',
  `ai_script` varchar(2000) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT 'AI话术（可选）',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_record_task_time` (`task_id`,`record_time`) USING BTREE,
  KEY `fk_record_member` (`member_id`),
  CONSTRAINT `fk_record_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_record_task` FOREIGN KEY (`task_id`) REFERENCES `t_followup_task` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=9004 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_followup_record`
--

LOCK TABLES `t_followup_record` WRITE;
/*!40000 ALTER TABLE `t_followup_record` DISABLE KEYS */;
INSERT INTO `t_followup_record` VALUES (9001,9001,142,'???','2026-03-14 09:20:00',85,'??','???????????????????','???????????????????????????','2026-03-14 09:20:00'),(9002,9004,150,'???','2026-03-15 10:00:00',82,'??','????????????????????','??????????????????????????','2026-03-15 10:00:00'),(9003,9005,143,'???','2026-03-12 14:30:00',90,'??','????????????????','??????????????????','2026-03-12 14:30:00');
/*!40000 ALTER TABLE `t_followup_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_followup_task`
--

DROP TABLE IF EXISTS `t_followup_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_followup_task` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `report_id` int DEFAULT NULL COMMENT '关联报告ID（可空）',
  `manager_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '管理员' COMMENT '健康管理师/管理员',
  `risk_level` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '风险等级快照',
  `due_date` date DEFAULT NULL COMMENT '随访到期日',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE/CLOSED',
  `goal` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '随访目标',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `done_time` datetime DEFAULT NULL COMMENT '完成时间',
  `done_note` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '完成备注',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_followup_manager_status_due` (`manager_name`,`status`,`due_date`) USING BTREE,
  KEY `idx_followup_member_time` (`member_id`,`created_time`) USING BTREE,
  KEY `fk_followup_report` (`report_id`),
  CONSTRAINT `fk_followup_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_followup_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=9007 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_followup_task`
--

LOCK TABLES `t_followup_task` WRITE;
/*!40000 ALTER TABLE `t_followup_task` DISABLE KEYS */;
INSERT INTO `t_followup_task` VALUES (9001,142,6,'???','???','2026-03-18','DONE','??????????','2026-03-12 15:10:00','2026-03-14 09:20:00','2026-03-14 09:20:00','???????????????'),(9002,145,8,'???','???','2026-03-20','PENDING','???????????','2026-03-14 08:50:00','2026-03-14 08:50:00',NULL,''),(9003,147,9,'???','???','2026-03-22','PENDING','???????????','2026-03-11 11:40:00','2026-03-11 11:40:00',NULL,''),(9004,150,10,'???','???','2026-03-28','DONE','???????????','2026-03-13 17:10:00','2026-03-15 10:00:00','2026-03-15 10:00:00','??????????????????'),(9005,143,11,'???','???','2026-03-25','DONE','???????????','2026-03-10 18:20:00','2026-03-12 14:30:00','2026-03-12 14:30:00','??????????'),(9006,151,NULL,'???','??','2026-03-30','PENDING','???????????????','2026-03-13 12:00:00','2026-03-13 12:00:00',NULL,'');
/*!40000 ALTER TABLE `t_followup_task` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_food`
--

DROP TABLE IF EXISTS `t_food`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_food` (
  `id` int NOT NULL AUTO_INCREMENT,
  `foodname` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `kind` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `size` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `age` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_food`
--

LOCK TABLES `t_food` WRITE;
/*!40000 ALTER TABLE `t_food` DISABLE KEYS */;
INSERT INTO `t_food` VALUES (1,'苹果','水果类','个','0-100'),(2,'香蕉','水果类','千克','0-100'),(3,'葡萄','水果类','克','0-100'),(16,'火龙果','水果类','千克','0-100'),(17,'火龙果(进口)','大豆类','个','0-100');
/*!40000 ALTER TABLE `t_food` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_health_report`
--

DROP TABLE IF EXISTS `t_health_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_health_report` (
  `id` int NOT NULL AUTO_INCREMENT,
  `order_id` int NOT NULL COMMENT '订单ID',
  `member_id` int NOT NULL COMMENT '会员ID',
  `report_no` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '报告编号',
  `report_date` date NOT NULL COMMENT '报告日期',
  `report_status` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'GENERATED' COMMENT '报告状态 GENERATED/PUBLISHED/INVALID/RESENT',
  `risk_level` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '风险等级',
  `abnormal_count` int DEFAULT '0' COMMENT '异常指标数量',
  `indicator_count` int DEFAULT '0' COMMENT '检测指标总数',
  `overall_summary` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '总评',
  `abnormal_summary` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '异常摘要',
  `key_indicators` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '关键指标',
  `institution_name` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '体检机构',
  `published_time` datetime DEFAULT NULL COMMENT '发布时间',
  `published_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '发布人',
  `query_count` int DEFAULT '0' COMMENT '查询次数',
  `version_no` int DEFAULT '1' COMMENT '当前版本号',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_health_report_no` (`report_no`) USING BTREE,
  KEY `idx_health_report_member_date` (`member_id`,`report_date`) USING BTREE,
  KEY `idx_health_report_status` (`report_status`) USING BTREE,
  KEY `idx_health_report_order` (`order_id`) USING BTREE,
  CONSTRAINT `fk_health_report_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_health_report_order` FOREIGN KEY (`order_id`) REFERENCES `t_order` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_health_report`
--

LOCK TABLES `t_health_report` WRITE;
/*!40000 ALTER TABLE `t_health_report` DISABLE KEYS */;
INSERT INTO `t_health_report` VALUES (1,109,142,'RPT202603090001','2026-03-09','PUBLISHED','中风险',1,3,'血压轻度偏高，建议持续生活方式干预。','血压轻度升高','血压、BMI、血糖','成都街道卫生处','2026-03-09 10:30:00','孙志伟',4,1,'2026-03-09 10:00:00','2026-03-15 22:48:21'),(2,112,145,'RPT202603100002','2026-03-10','PUBLISHED','高风险',2,4,'存在代谢风险，建议尽快复查并随访。','血糖、血脂异常','血糖、总胆固醇、BMI','成都街道卫生处','2026-03-10 14:00:00','周宏斌',4,1,'2026-03-10 13:20:00','2026-03-15 22:48:21'),(3,110,143,'RPT202603100003','2026-03-10','GENERATED','低风险',0,3,'本次体检整体平稳，建议保持规律作息。','未见明显异常','血糖、血脂、BMI','成都东方医院',NULL,NULL,1,1,'2026-03-10 11:00:00','2026-03-10 11:00:00'),(4,113,146,'RPT202603070004','2026-03-07','PUBLISHED','中风险',1,3,'需关注心血管相关指标，建议一个月后复检。','胆固醇轻度升高','总胆固醇、血压、BMI','成都东方医院','2026-03-07 15:30:00','李茂文',4,1,'2026-03-07 14:50:00','2026-03-15 22:48:21'),(5,115,144,'RPT202603100005','2026-03-10','PUBLISHED','中风险',1,3,'建议继续监测血压并优化运动频率。','血压偏高','血压、血糖、BMI','四川师范大学校医院','2026-03-10 16:30:00','万家鑫',4,1,'2026-03-10 16:00:00','2026-03-15 22:48:21'),(6,116,142,'RPT202602120006','2026-02-12','PUBLISHED','???',1,4,'??????????????????????????','???????','???BMI??????????','???????','2026-02-12 15:00:00','???',2,1,'2026-02-12 14:20:00','2026-02-12 15:00:00'),(7,117,142,'RPT202601150007','2026-01-15','PUBLISHED','???',2,4,'????????????????????????','?????BMI??','???BMI??????????','???????','2026-01-15 16:10:00','???',1,1,'2026-01-15 15:35:00','2026-01-15 16:10:00'),(8,118,145,'RPT202602140008','2026-02-14','PUBLISHED','???',1,4,'??????????????????????????','??????','????????????BMI???','???????','2026-02-14 17:20:00','???',1,1,'2026-02-14 16:45:00','2026-02-14 17:20:00'),(9,119,147,'RPT202603110009','2026-03-11','PUBLISHED','???',0,4,'???????????????????????','??????','?????????BMI','???????','2026-03-11 11:30:00','???',0,1,'2026-03-11 11:00:00','2026-03-11 11:30:00'),(10,122,150,'RPT202603130010','2026-03-13','PUBLISHED','???',1,4,'?????????????????????????','??????','??????????BMI???','???????','2026-03-13 17:00:00','???',0,1,'2026-03-13 16:20:00','2026-03-13 17:00:00'),(11,110,143,'RPT202603100011','2026-03-10','PUBLISHED','???',0,3,'???????????????????????','??????','??????BMI','??????','2026-03-10 18:00:00','???',3,2,'2026-03-10 11:00:00','2026-03-10 18:00:00');
/*!40000 ALTER TABLE `t_health_report` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_health_report_access_log`
--

DROP TABLE IF EXISTS `t_health_report_access_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_health_report_access_log` (
  `id` int NOT NULL AUTO_INCREMENT,
  `report_id` int NOT NULL COMMENT '报告ID',
  `member_id` int DEFAULT NULL COMMENT '会员ID（用户侧访问时）',
  `operator` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '操作者（用户名/手机号等）',
  `role` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT 'MEMBER/MANAGER/ADMIN',
  `action` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'VIEW_DETAIL/PDF_INLINE/PDF_DOWNLOAD/EXPORT',
  `channel` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT 'MOBILE/BACKEND',
  `remark` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_access_report_time` (`report_id`,`created_time`) USING BTREE,
  KEY `idx_access_member_time` (`member_id`,`created_time`) USING BTREE,
  KEY `idx_access_action` (`action`) USING BTREE,
  CONSTRAINT `fk_access_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_access_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_health_report_access_log`
--

LOCK TABLES `t_health_report_access_log` WRITE;
/*!40000 ALTER TABLE `t_health_report_access_log` DISABLE KEYS */;
INSERT INTO `t_health_report_access_log` VALUES (1,1,NULL,'孙志伟','MANAGER','VIEW_DETAIL','BACKEND','seed data','2026-03-09 10:40:00'),(2,1,NULL,'孙志伟','MANAGER','PDF_DOWNLOAD','BACKEND','seed data','2026-03-09 10:42:00'),(3,2,NULL,'周宏斌','MANAGER','VIEW_DETAIL','BACKEND','seed data','2026-03-10 14:10:00'),(4,4,NULL,'李茂文','MANAGER','AUDIT_REJECT','BACKEND','seed data','2026-03-07 16:00:00'),(5,5,NULL,'万家鑫','MANAGER','PDF_INLINE','BACKEND','seed data','2026-03-10 16:40:00');
/*!40000 ALTER TABLE `t_health_report_access_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_health_report_audit`
--

DROP TABLE IF EXISTS `t_health_report_audit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_health_report_audit` (
  `id` int NOT NULL AUTO_INCREMENT,
  `report_id` int NOT NULL COMMENT '报告ID',
  `audit_status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'PENDING/APPROVED/REJECTED',
  `auditor` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'system' COMMENT '审核人',
  `signature` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '签名/盖章人',
  `remark` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '审核备注',
  `audit_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_audit_report_time` (`report_id`,`audit_time`) USING BTREE,
  KEY `idx_audit_status` (`audit_status`) USING BTREE,
  CONSTRAINT `fk_audit_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_health_report_audit`
--

LOCK TABLES `t_health_report_audit` WRITE;
/*!40000 ALTER TABLE `t_health_report_audit` DISABLE KEYS */;
INSERT INTO `t_health_report_audit` VALUES (1,1,'APPROVED','孙志伟','孙志伟','审核通过','2026-03-09 10:35:00'),(2,2,'APPROVED','周宏斌','周宏斌','审核通过','2026-03-10 14:05:00'),(3,3,'PENDING','李茂文','李茂文','待审核','2026-03-10 11:05:00'),(4,4,'REJECTED','李茂文','李茂文','指标说明需补充','2026-03-07 16:00:00'),(5,5,'APPROVED','万家鑫','万家鑫','审核通过','2026-03-10 16:35:00');
/*!40000 ALTER TABLE `t_health_report_audit` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_health_report_item`
--

DROP TABLE IF EXISTS `t_health_report_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_health_report_item` (
  `id` int NOT NULL AUTO_INCREMENT,
  `report_id` int NOT NULL COMMENT '报告ID',
  `member_id` int NOT NULL COMMENT '会员ID',
  `indicator_code` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '指标编码',
  `indicator_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '指标名称',
  `value_num` decimal(10,2) DEFAULT NULL COMMENT '数值型结果',
  `value_text` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '文本型结果',
  `unit` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '单位',
  `ref_min` decimal(10,2) DEFAULT NULL COMMENT '参考下限',
  `ref_max` decimal(10,2) DEFAULT NULL COMMENT '参考上限',
  `is_abnormal` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否异常 0/1',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_report_item_report` (`report_id`) USING BTREE,
  KEY `idx_report_item_member_code` (`member_id`,`indicator_code`,`created_time`) USING BTREE,
  CONSTRAINT `fk_report_item_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_report_item_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_health_report_item`
--

LOCK TABLES `t_health_report_item` WRITE;
/*!40000 ALTER TABLE `t_health_report_item` DISABLE KEYS */;
INSERT INTO `t_health_report_item` VALUES (1,1,142,'BP_SYS','血压(收缩压)',145.00,NULL,'mmHg',90.00,140.00,1,'2026-03-09 10:00:00'),(2,1,142,'BMI','BMI',23.10,NULL,'',18.50,24.00,0,'2026-03-09 10:00:00'),(3,1,142,'GLU','空腹血糖',5.40,NULL,'mmol/L',3.90,6.10,0,'2026-03-09 10:00:00'),(4,2,145,'GLU','空腹血糖',7.20,NULL,'mmol/L',3.90,6.10,1,'2026-03-10 13:20:00'),(5,2,145,'TC','总胆固醇',5.80,NULL,'mmol/L',3.10,5.20,1,'2026-03-10 13:20:00'),(6,2,145,'BMI','BMI',24.20,NULL,'',18.50,24.00,1,'2026-03-10 13:20:00'),(7,2,145,'BP_DIA','血压(舒张压)',88.00,NULL,'mmHg',60.00,90.00,0,'2026-03-10 13:20:00'),(8,3,143,'GLU','空腹血糖',5.10,NULL,'mmol/L',3.90,6.10,0,'2026-03-10 11:00:00'),(9,3,143,'TC','总胆固醇',4.60,NULL,'mmol/L',3.10,5.20,0,'2026-03-10 11:00:00'),(10,3,143,'BMI','BMI',22.00,NULL,'',18.50,24.00,0,'2026-03-10 11:00:00'),(11,4,146,'TC','总胆固醇',5.40,NULL,'mmol/L',3.10,5.20,1,'2026-03-07 14:50:00'),(12,4,146,'BP_SYS','血压(收缩压)',138.00,NULL,'mmHg',90.00,140.00,0,'2026-03-07 14:50:00'),(13,4,146,'BMI','BMI',23.50,NULL,'',18.50,24.00,0,'2026-03-07 14:50:00'),(14,5,144,'BP_SYS','血压(收缩压)',143.00,NULL,'mmHg',90.00,140.00,1,'2026-03-10 16:00:00'),(15,5,144,'GLU','空腹血糖',5.70,NULL,'mmol/L',3.90,6.10,0,'2026-03-10 16:00:00'),(16,5,144,'BMI','BMI',24.00,NULL,'',18.50,24.00,0,'2026-03-10 16:00:00');
/*!40000 ALTER TABLE `t_health_report_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_health_report_version`
--

DROP TABLE IF EXISTS `t_health_report_version`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_health_report_version` (
  `id` int NOT NULL AUTO_INCREMENT,
  `report_id` int NOT NULL COMMENT '报告ID',
  `version_no` int NOT NULL COMMENT '版本号',
  `report_status` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '报告状态',
  `risk_level` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '风险等级',
  `abnormal_count` int DEFAULT '0' COMMENT '异常指标数量',
  `indicator_count` int DEFAULT '0' COMMENT '检测指标总数',
  `overall_summary` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '总评',
  `abnormal_summary` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '异常摘要',
  `operation_type` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '操作类型',
  `operation_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'system' COMMENT '操作人',
  `change_note` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '变更说明',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_report_version` (`report_id`,`version_no`) USING BTREE,
  KEY `idx_report_version_time` (`report_id`,`created_time`) USING BTREE,
  CONSTRAINT `fk_health_report_version_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_health_report_version`
--

LOCK TABLES `t_health_report_version` WRITE;
/*!40000 ALTER TABLE `t_health_report_version` DISABLE KEYS */;
INSERT INTO `t_health_report_version` VALUES (1,1,1,'PUBLISHED','中风险',1,3,'血压轻度偏高，建议持续生活方式干预。','血压轻度升高','GENERATE','孙志伟','生成并发布初版报告','2026-03-09 10:30:00'),(2,2,1,'PUBLISHED','高风险',2,4,'存在代谢风险，建议尽快复查并随访。','血糖、血脂异常','GENERATE','周宏斌','生成并发布初版报告','2026-03-10 14:00:00'),(3,3,1,'GENERATED','低风险',0,3,'本次体检整体平稳，建议保持规律作息。','未见明显异常','GENERATE','李茂文','生成待审核报告','2026-03-10 11:00:00'),(4,4,1,'PUBLISHED','中风险',1,3,'需关注心血管相关指标，建议一个月后复检。','胆固醇轻度升高','GENERATE','李茂文','生成并发布初版报告','2026-03-07 15:30:00'),(5,5,1,'PUBLISHED','中风险',1,3,'建议继续监测血压并优化运动频率。','血压偏高','GENERATE','万家鑫','生成并发布初版报告','2026-03-10 16:30:00');
/*!40000 ALTER TABLE `t_health_report_version` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_intervention_feedback`
--

DROP TABLE IF EXISTS `t_intervention_feedback`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_intervention_feedback` (
  `id` int NOT NULL AUTO_INCREMENT,
  `record_id` int NOT NULL COMMENT '干预记录ID',
  `member_id` int NOT NULL COMMENT '会员ID',
  `confirm_status` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '已确认' COMMENT '确认状态',
  `feedback_text` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '反馈内容',
  `feedback_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '反馈时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_record_member` (`record_id`,`member_id`) USING BTREE,
  KEY `idx_feedback_member` (`member_id`,`feedback_time`) USING BTREE,
  CONSTRAINT `fk_feedback_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_feedback_record` FOREIGN KEY (`record_id`) REFERENCES `t_intervention_plan_record` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=9204 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_intervention_feedback`
--

LOCK TABLES `t_intervention_feedback` WRITE;
/*!40000 ALTER TABLE `t_intervention_feedback` DISABLE KEYS */;
INSERT INTO `t_intervention_feedback` VALUES (9201,9102,142,'???','??????????????????','2026-03-13 08:30:00'),(9202,9105,145,'???','?????????????????','2026-03-14 19:10:00'),(9203,9106,147,'???','??????????????????','2026-03-12 20:00:00');
/*!40000 ALTER TABLE `t_intervention_feedback` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_intervention_plan`
--

DROP TABLE IF EXISTS `t_intervention_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_intervention_plan` (
  `member_id` int NOT NULL COMMENT '会员ID',
  `food_plan` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '饮食方案',
  `sport_plan` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '运动方案',
  `comment` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `updated_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'system' COMMENT '最后编辑人',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后编辑时间',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/CLOSED',
  `goal_achieved` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否达标 0否 1是',
  `achieved_note` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '达标说明',
  `close_reason` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '关闭原因',
  `close_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '关闭人',
  `close_time` datetime DEFAULT NULL COMMENT '关闭时间',
  PRIMARY KEY (`member_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_intervention_plan`
--

LOCK TABLES `t_intervention_plan` WRITE;
/*!40000 ALTER TABLE `t_intervention_plan` DISABLE KEYS */;
INSERT INTO `t_intervention_plan` VALUES (142,'??????????????','????4????40??','??????????????','???','2026-03-12 10:00:00','ACTIVE',0,'','','',NULL),(143,'????????????????','????2??????9000+','????????????????','???','2026-03-10 09:30:00','ACTIVE',0,'','','',NULL),(145,'???????????????','????3????????','??????????????','???','2026-03-13 11:20:00','ACTIVE',0,'','','',NULL),(147,'???????????','??????2????2?','???????????????','???','2026-03-11 16:00:00','ACTIVE',0,'','','',NULL),(150,'?????????????','????????????4?','?????????????','???','2026-03-13 16:30:00','ACTIVE',0,'','','',NULL);
/*!40000 ALTER TABLE `t_intervention_plan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_intervention_plan_record`
--

DROP TABLE IF EXISTS `t_intervention_plan_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_intervention_plan_record` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `version_no` int NOT NULL COMMENT '版本号',
  `food_plan` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '饮食方案',
  `sport_plan` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '运动方案',
  `comment` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `updated_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'system' COMMENT '更新人',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  `change_reason` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '变更原因',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/CLOSED',
  `goal_achieved` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否达标 0否 1是',
  `achieved_note` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '达标说明',
  `close_reason` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '关闭原因',
  `close_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '关闭人',
  `close_time` datetime DEFAULT NULL COMMENT '关闭时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_member_version` (`member_id`,`version_no`) USING BTREE,
  KEY `idx_member_updated` (`member_id`,`updated_time`) USING BTREE,
  CONSTRAINT `fk_plan_record_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=9108 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_intervention_plan_record`
--

LOCK TABLES `t_intervention_plan_record` WRITE;
/*!40000 ALTER TABLE `t_intervention_plan_record` DISABLE KEYS */;
INSERT INTO `t_intervention_plan_record` VALUES (9101,142,1,'?????????????','????3????30??','???????????','???','2026-02-12 15:30:00','????','ACTIVE',0,'','','',NULL),(9102,142,2,'??????????????','????4????40??','???????????????','???','2026-03-12 10:00:00','??????','ACTIVE',0,'','','',NULL),(9103,143,1,'????????????????','????2??????9000+','??????????','???','2026-03-10 09:30:00','????','ACTIVE',0,'','','',NULL),(9104,145,1,'????????????','????2????25??','??????????????','???','2026-02-14 17:40:00','????','ACTIVE',0,'','','',NULL),(9105,145,2,'???????????????','????3????????','????????????','???','2026-03-13 11:20:00','??????','ACTIVE',0,'','','',NULL),(9106,147,1,'???????????','??????2????2?','???????????','???','2026-03-11 16:00:00','????','ACTIVE',0,'','','',NULL),(9107,150,1,'?????????????','????????????4?','??????????????','???','2026-03-13 16:30:00','????','ACTIVE',0,'','','',NULL);
/*!40000 ALTER TABLE `t_intervention_plan_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_member`
--

DROP TABLE IF EXISTS `t_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_member` (
  `id` int NOT NULL AUTO_INCREMENT,
  `fileNumber` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `name` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sex` varchar(8) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `idCard` varchar(18) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `phoneNumber` varchar(11) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `regTime` date DEFAULT NULL,
  `password` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `email` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `birthday` date DEFAULT NULL,
  `heightCm` int DEFAULT NULL COMMENT '身高(cm)',
  `weightKg` float DEFAULT NULL COMMENT '体重(kg)',
  `bloodType` varchar(8) DEFAULT '' COMMENT '血型',
  `remark` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `healthmanager` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `fk_member_user` (`healthmanager`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=153 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_member`
--

LOCK TABLES `t_member` WRITE;
/*!40000 ALTER TABLE `t_member` DISABLE KEYS */;
INSERT INTO `t_member` VALUES (82,'1','????A','1','123456789000999999','13035059310','2019-03-08','e10adc3949ba59abbe56e057f20f883e','demo_member@health.test','1997-05-26',NULL,NULL,'',NULL,'王雨婷'),(83,'2','周宏','1','123456789000999999','18956101526','2019-03-11',NULL,'zhouhong83@demo.com','1998-09-15',176,71,'B',NULL,'admin'),(84,'3','孙志伟','1','510101194407010017','18256589787','2019-03-13',NULL,'sunzhiwei84@demo.com','1944-07-01',168,63,'O','????????','admin'),(85,'M2019004','??','2','510101199910010024','18912344321','2019-03-06',NULL,'zhaoyue85@demo.com','1999-10-01',160,52,'A','????????','test'),(86,'M2019005','??','1','510101199909250018','14785233258','2019-04-04',NULL,'wangning86@demo.com','1999-09-25',175,68,'O','????????','仲飞'),(88,'6','王伦','1','23422342313131','13856513229','2019-04-10',NULL,NULL,'1984-06-24',NULL,NULL,'','8799879','仲飞'),(89,'M2018007','??','2','510101197006240028','14788888888','2018-12-01',NULL,'dongning89@demo.com','1970-06-24',162,59,'B','????????','admin'),(90,'8','吴彦祖','1','79797685567565','18999996666','2018-12-02',NULL,NULL,'1983-09-24',NULL,NULL,'',NULL,'DongZheng'),(101,'9','蓝莫','1','342201201307101123','18885211234','2020-09-26',NULL,NULL,'2013-07-10',NULL,NULL,'',NULL,'test'),(111,'M2020010','??','1','510101197809020031','13856513229','2020-09-26',NULL,'chenbai111@demo.com','1978-09-02',169,66,'A','????????','test'),(113,'11','???','1','340602199705260617','17688825511','2021-07-06',NULL,'sunwenhao113@demo.com','1997-05-26',178,75,'AB','????????','DongZheng'),(114,'12','???','1','510101199107200038','13855055184','2020-09-26',NULL,'tangruize114@demo.com','1991-07-20',181,79,'O','????????','DongZheng'),(116,'M2020013','??','2','510101201607050044','13035059310','2020-09-27',NULL,'haoqing116@demo.com','2016-07-05',142,36,'A','?????',NULL),(117,'M2020014','???','1','510101200906300055','18355784189','2020-10-06',NULL,'suwenchuan117@demo.com','2009-06-30',150,43,'B','?????',NULL),(119,'M2021015','???','2','510101200906290066','13545282456','2021-07-28',NULL,'linqinghe119@demo.com','2009-06-29',148,42,'O','?????',NULL),(120,'M2021016','???','1','510101200105050077','13545867987','2021-07-28',NULL,'youyongci120@demo.com','2001-05-05',171,63,'A','??????','仲飞'),(121,'M2021017','???','2','510101201207020088','18155661236','2021-07-22',NULL,'madoudou121@demo.com','2012-07-02',136,34,'AB','????','仲飞'),(122,'M2021018','???','2','510101200107290099','15656998878','2021-07-07',NULL,'wangtingting122@demo.com','2001-07-29',164,53,'B','??????','DongZheng'),(123,'M2021019','??','2','510101199607110101','18866666666','2021-07-31',NULL,'zhengya123@demo.com','1996-07-11',167,57,'O','????????','仲飞'),(124,'10','张珊珊','2',NULL,'18156997417','2021-07-31',NULL,NULL,'1998-07-06',NULL,NULL,'',NULL,'仲飞'),(127,'M2021027','???','2','510101200102090042','18989899900','2021-08-26','e10adc3949ba59abbe56e057f20f883e','shizhenxiang127@demo.com','2001-02-09',163,55,'AB','????????','admin'),(129,'M2021029','??','1','440105199811300413','15816860473','2021-12-07',NULL,'huangxi129@demo.com','1998-11-30',174,69,'A','????????','admin'),(130,'M2021030','???','1','441225200011160710','15816860474','2021-12-06','96aef7390b7e6bd54c9acf0a7a7f6d3c','huangxiran130@demo.com','2000-11-16',176,70,'O','????????','admin'),(131,'M2021031','???','2','510101199612150048','18880101311','2021-12-09','e10adc3949ba59abbe56e057f20f883e','zhoukexin131@demo.com','1996-12-15',165,54,'A','????????','admin'),(132,'M2021032','???','2','510101199408220052','18880101312','2021-12-09','e10adc3949ba59abbe56e057f20f883e','xuanran132@demo.com','1994-08-22',166,52,'B','????????','admin'),(133,'M2021033','???','1','510101199604180071','18880101313','2021-12-27','e10adc3949ba59abbe56e057f20f883e','hejianing133@demo.com','1996-04-18',171,64,'O','????????','admin'),(134,'M2021034','???','1','510101199302270081','18880101314','2022-01-13','47511dc33cd8f419e9d97924ac3bbcd3','liangsiyuan134@demo.com','1993-02-27',178,72,'B','????????','admin'),(135,'M20220135','???','1','510101199201170053','18880101315','2022-01-17','e10adc3949ba59abbe56e057f20f883e','lichenxi135@demo.com','1992-01-17',177,73,'A','????????','admin'),(136,'M20220136','???','2','510101199202110064','18880101316','2022-02-08',NULL,'zhangshanran136@demo.com','1992-02-11',168,55,'AB','????????','admin'),(137,'M20220137','???','1','510101199004220065','17337989855','2022-04-22',NULL,'mapengfei137@demo.com','1990-04-22',179,74,'O','????????','admin'),(138,'M20220138','??','1','345678123412123412','18666666666','2022-05-08',NULL,'wangcheng138@demo.com','1981-05-09',182,80,'B','????????','admin'),(141,'M20220141','???','1','510101199805010075','18877889999',NULL,'e10adc3949ba59abbe56e057f20f883e','chenxingdi141@demo.com','1998-05-01',173,67,'A','????????','孙志伟'),(142,'24A001','机构12样本A','1','510101199003120011','13900000012','2026-03-09',NULL,'sample12a@demo.com','1990-03-12',172,69,'O','机构联调样本','孙志伟'),(143,'24A002','机构13样本B','2','510101198805080022','13900000013','2026-03-10',NULL,'sample13b@demo.com','1988-05-08',165,56,'A','机构联调样本','李茂文'),(144,'24A003','机构15样本C','1','510101197611090033','13900000015','2026-03-08',NULL,'sample15c@demo.com','1976-11-09',178,74,'B','机构联调样本','万家鑫'),(145,'24A004','机构12样本D','2','510101201405200044','13900000016','2026-03-06',NULL,'sample12d@demo.com','2014-05-20',158,48,'O','机构联调样本','周宏斌'),(146,'24A005','机构13样本E','1','510101196309140055','13900000017','2026-03-07',NULL,'sample13e@demo.com','1963-09-14',170,72,'AB','机构联调样本','孙志伟'),(147,'24A006','??12??F','2','510101199210180061','13900000018','2026-03-11',NULL,'sample12f@demo.com','1992-10-18',161,54,'A','????????','???'),(148,'24A007','??13??G','1','510101198412250072','13900000019','2026-03-11',NULL,'sample13g@demo.com','1984-12-25',176,73,'O','????????','???'),(149,'24A008','??15??H','2','510101197904090083','13900000020','2026-03-12',NULL,'sample15h@demo.com','1979-04-09',163,58,'B','????????','???'),(150,'24A009','??12??I','1','510101198907160094','13900000021','2026-03-12',NULL,'sample12i@demo.com','1989-07-16',174,77,'AB','????????','???'),(151,'24A010','??13??J','1','510101196803020105','13900000022','2026-03-13',NULL,'sample13j@demo.com','1968-03-02',170,69,'A','????????','???'),(152,'24A011','??15??K','2','510101200104270116','13900000023','2026-03-13',NULL,'sample15k@demo.com','2001-04-27',166,57,'O','????????','???');
/*!40000 ALTER TABLE `t_member` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_member_family`
--

DROP TABLE IF EXISTS `t_member_family`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_member_family` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '姓名',
  `phone` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '联系电话',
  `relationship` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '关系',
  `id_card` varchar(18) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '身份证号',
  `sex` varchar(8) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '性别',
  `birthday` date DEFAULT NULL COMMENT '生日',
  `remark` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `updated_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'system' COMMENT '最后编辑人',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后编辑时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_member_relation` (`member_id`,`name`,`phone`) USING BTREE,
  UNIQUE KEY `uk_member_id_card` (`member_id`,`id_card`) USING BTREE,
  CONSTRAINT `fk_family_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_member_family`
--

LOCK TABLES `t_member_family` WRITE;
/*!40000 ALTER TABLE `t_member_family` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_member_family` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_member_message`
--

DROP TABLE IF EXISTS `t_member_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_member_message` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `category` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM/ORDER/REPORT/CONSULT',
  `title` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '标题',
  `content` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '内容',
  `link_type` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT 'ORDER_DETAIL/REPORT_DETAIL/CONSULT_CENTER/URL',
  `link_id` int DEFAULT NULL COMMENT '关联ID',
  `link_url` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '跳转URL',
  `is_read` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否已读 0否 1是',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_msg_member_time` (`member_id`,`created_time`) USING BTREE,
  KEY `idx_msg_member_read` (`member_id`,`is_read`) USING BTREE,
  KEY `idx_msg_member_category` (`member_id`,`category`) USING BTREE,
  CONSTRAINT `fk_message_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_member_message`
--

LOCK TABLES `t_member_message` WRITE;
/*!40000 ALTER TABLE `t_member_message` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_member_message` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_member_setmeal_favorite`
--

DROP TABLE IF EXISTS `t_member_setmeal_favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_member_setmeal_favorite` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `setmeal_id` int NOT NULL COMMENT '套餐ID',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_member_setmeal` (`member_id`,`setmeal_id`) USING BTREE,
  KEY `idx_favorite_setmeal` (`setmeal_id`) USING BTREE,
  CONSTRAINT `fk_favorite_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_favorite_setmeal` FOREIGN KEY (`setmeal_id`) REFERENCES `t_setmeal` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_member_setmeal_favorite`
--

LOCK TABLES `t_member_setmeal_favorite` WRITE;
/*!40000 ALTER TABLE `t_member_setmeal_favorite` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_member_setmeal_favorite` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_menu`
--

DROP TABLE IF EXISTS `t_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_menu` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `linkUrl` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `path` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `priority` int DEFAULT NULL,
  `icon` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `description` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `parentMenuId` int DEFAULT NULL,
  `level` int DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `FK_Reference_13` (`parentMenuId`) USING BTREE,
  CONSTRAINT `t_menu_ibfk_1` FOREIGN KEY (`parentMenuId`) REFERENCES `t_menu` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=46 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_menu`
--

LOCK TABLES `t_menu` WRITE;
/*!40000 ALTER TABLE `t_menu` DISABLE KEYS */;
INSERT INTO `t_menu` VALUES (1,'会员管理',NULL,'2',1,'fa-user-md','',NULL,1),(2,'会员档案','member.html','/2-2',1,NULL,NULL,1,2),(5,'预约管理',NULL,'3',2,'fa-tty',NULL,NULL,1),(7,'预约设置','ordersetting.html','/3-2',2,NULL,NULL,5,2),(8,'套餐管理','setmeal.html','/3-3',3,NULL,NULL,5,2),(9,'检查组管理','checkgroup.html','/3-4',4,NULL,NULL,5,2),(10,'检查项管理','checkitem.html','/3-5',5,NULL,NULL,5,2),(13,'统计分析',NULL,'5',4,'fa-heartbeat',NULL,NULL,1),(14,'会员数量','report_member.html','/5-1',1,NULL,NULL,13,2),(15,'系统设置',NULL,'6',5,'fa-users',NULL,NULL,1),(16,'菜单管理','menu.html','/6-2',2,NULL,NULL,15,2),(17,'权限管理','permission.html','/6-1',1,NULL,NULL,15,2),(18,'角色管理','role.html','/6-4',4,NULL,NULL,15,2),(19,'用户管理','user.html','/6-3',3,NULL,NULL,15,2),(20,'套餐占比','report_setmeal.html','/5-2',2,NULL,NULL,13,2),(21,'运营数据','report_business.html','/5-3',3,NULL,NULL,13,2),(29,'预约订单管理','order.html','/3-6',1,NULL,NULL,5,2),(30,'健康干预信息管理','booking.html','/3-7',1,NULL,NULL,5,2),(32,'体检机构',NULL,'7',6,'fa-stethoscope',NULL,NULL,1),(33,'体检机构预览','map.html','/7-1',1,NULL,NULL,32,2),(34,'体检机构管理','address.html','/7-2',2,NULL,NULL,32,2),(35,'日志管理','syslog.html','/8-1',1,NULL,NULL,15,4),(36,'知识库',NULL,'8',7,'fa-book',NULL,NULL,1),(37,'饮食库','food.html','/8-1',1,NULL,NULL,36,2),(38,'运动库','sport.html','/8-2',2,NULL,NULL,36,2),(39,'年龄分布统计','report_age.html','/3-4',4,NULL,NULL,13,2),(41,'健康管理','123.html','/8-1',1,NULL,NULL,15,1),(42,'健康报告指标','report_health_metrics.html','/5-4',4,NULL,NULL,13,2),(43,'管理师工作量','report_manager.html','/5-5',5,NULL,NULL,13,2),(44,'会员性别统计','report_person.html','/5-6',6,NULL,NULL,13,2),(45,'报告审核','report_audit.html','/5-7',7,NULL,NULL,13,2);
/*!40000 ALTER TABLE `t_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_message_send_log`
--

DROP TABLE IF EXISTS `t_message_send_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_message_send_log` (
  `id` int NOT NULL AUTO_INCREMENT,
  `template_code` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '模板编码',
  `channel` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'IN_APP/EMAIL',
  `member_id` int DEFAULT NULL COMMENT '会员ID（站内消息）',
  `recipient` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '接收人（邮箱等）',
  `category` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT 'SYSTEM/ORDER/REPORT/CONSULT',
  `link_type` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT 'ORDER_DETAIL/REPORT_DETAIL/CONSULT_CENTER/URL',
  `link_id` int DEFAULT NULL COMMENT '关联ID',
  `link_url` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '跳转URL',
  `title` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '标题',
  `content` varchar(1000) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '内容',
  `status` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  `fail_reason` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '失败原因',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT '重试次数',
  `last_retry_time` datetime DEFAULT NULL COMMENT '最后重试时间',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_log_member_time` (`member_id`,`created_time`) USING BTREE,
  KEY `idx_log_status_time` (`status`,`created_time`) USING BTREE,
  KEY `idx_log_tpl` (`template_code`) USING BTREE,
  KEY `idx_log_channel` (`channel`) USING BTREE,
  CONSTRAINT `fk_sendlog_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_message_send_log`
--

LOCK TABLES `t_message_send_log` WRITE;
/*!40000 ALTER TABLE `t_message_send_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_message_send_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_message_template`
--

DROP TABLE IF EXISTS `t_message_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_message_template` (
  `id` int NOT NULL AUTO_INCREMENT,
  `code` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '模板编码（唯一）',
  `name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '模板名称',
  `category` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM/ORDER/REPORT/CONSULT',
  `channel` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'IN_APP' COMMENT 'IN_APP/EMAIL/BOTH',
  `title_tpl` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '' COMMENT '标题模板',
  `content_tpl` varchar(1000) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '内容模板',
  `enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用 0否 1是',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_tpl_code` (`code`) USING BTREE,
  KEY `idx_tpl_category` (`category`) USING BTREE,
  KEY `idx_tpl_channel` (`channel`) USING BTREE,
  KEY `idx_tpl_enabled` (`enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_message_template`
--

LOCK TABLES `t_message_template` WRITE;
/*!40000 ALTER TABLE `t_message_template` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_message_template` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_order`
--

DROP TABLE IF EXISTS `t_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_order` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int DEFAULT NULL COMMENT '员会id',
  `orderDate` date DEFAULT NULL COMMENT '约预日期',
  `orderType` varchar(8) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '约预类型 电话预约/微信预约',
  `orderStatus` varchar(8) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '预约状态（是否到诊）',
  `setmeal_id` int DEFAULT NULL COMMENT '餐套id',
  `food` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sport` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `healthName` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `suggestion` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `address_id` int DEFAULT NULL,
  `patientName` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '体检人姓名',
  `patientIdCard` varchar(18) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '体检人身份证号',
  `cancelTime` datetime DEFAULT NULL COMMENT '取消时间',
  `cancelReason` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '取消原因',
  `suggestionStatus` varchar(16) NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
  `suggestionAuditBy` varchar(64) DEFAULT NULL COMMENT '审核人',
  `suggestionAuditTime` datetime DEFAULT NULL COMMENT '审核时间',
  `suggestionAuditRemark` varchar(255) DEFAULT NULL COMMENT '审核备注/驳回原因',
  `rescheduleCount` int NOT NULL DEFAULT '0' COMMENT '改期次数',
  `rescheduleTime` datetime DEFAULT NULL COMMENT '最近一次改期时间',
  `rescheduleReason` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '最近一次改期原因',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `key_member_id` (`member_id`) USING BTREE,
  KEY `key_setmeal_id` (`setmeal_id`) USING BTREE,
  KEY `key_address_id` (`address_id`) USING BTREE,
  KEY `idx_member_patient` (`member_id`,`patientIdCard`) USING BTREE,
  KEY `idx_order_cancel_time` (`cancelTime`) USING BTREE,
  KEY `idx_order_reschedule_time` (`rescheduleTime`) USING BTREE,
  CONSTRAINT `t_order_ibfk_1` FOREIGN KEY (`address_id`) REFERENCES `t_address` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_order_ibfk_2` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_order_ibfk_3` FOREIGN KEY (`setmeal_id`) REFERENCES `t_setmeal` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=124 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_order`
--

LOCK TABLES `t_order` WRITE;
/*!40000 ALTER TABLE `t_order` DISABLE KEYS */;
INSERT INTO `t_order` VALUES (23,90,'2020-09-28','电话预约','未到诊',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(94,119,'2021-07-29','电话预约','未到诊',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(98,127,'2021-12-09','微信预约','已到诊',25,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(99,130,'2021-12-08','微信预约','已到诊',25,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(100,130,'2021-12-10','微信预约','未到诊',25,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(101,130,'2021-12-09','微信预约','未到诊',25,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(102,130,'2021-12-11','电话预约','未到诊',25,NULL,NULL,NULL,NULL,12,NULL,NULL,NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(103,133,'2021-12-29','微信预约','已到诊',25,'苹果,香蕉,葡萄,火龙果,火龙果(进口)','背部拉伸,碾压脊柱,扭转脊柱的坐位拉伸','admin','?????????????????????????',12,'???','510101199604180071',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(104,135,'2022-01-18','电话预约','未到诊',12,NULL,NULL,NULL,NULL,12,'???','510101199201170053',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(105,137,'2022-04-24','微信预约','未到诊',25,NULL,NULL,NULL,NULL,13,'???','510101199004220065',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(106,127,'2022-05-07','微信预约','已到诊',12,'苹果,香蕉,葡萄','背部拉伸,碾压脊柱,扭转脊柱的坐位拉伸','admin','???????????????????????',12,'???','510101200102090042',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(107,138,'2022-05-11','微信预约','已到诊',12,'苹果,香蕉,火龙果','跑步,背部拉伸','admin','?????????????????????',12,'??','345678123412123412',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(108,127,'2022-05-12','微信预约','未到诊',12,NULL,NULL,NULL,NULL,12,'???','510101200102090042',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(109,142,'2026-03-09','微信预约','已到诊',12,'燕麦,鸡胸肉','快走,拉伸','孙志伟','控制油盐，保持规律运动',12,'机构12样本A','510101199003120011',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(110,143,'2026-03-10','电话预约','未到诊',25,NULL,NULL,NULL,NULL,13,'机构13样本B','510101198805080022',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(111,144,'2026-03-08','微信预约','已取消',12,NULL,NULL,NULL,NULL,15,'机构15样本C','510101197611090033','2026-03-08 09:30:00','临时有事','APPROVED',NULL,NULL,NULL,0,NULL,NULL),(112,145,'2026-03-10','微信预约','已到诊',25,'蔬菜,鱼肉','慢跑,力量训练','周宏斌','建议复查血脂并持续干预',12,'机构12样本D','510101201405200044',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(113,146,'2026-03-07','微信预约','已到诊',12,'低糖饮食','散步,平衡训练','李茂文','注意控制体重，保持睡眠',13,'机构13样本E','510101196309140055',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(114,143,'2026-03-09','电话预约','已取消',25,NULL,NULL,NULL,NULL,13,'机构13样本B','510101198805080022','2026-03-09 16:00:00','行程冲突','APPROVED',NULL,NULL,NULL,0,NULL,NULL),(115,144,'2026-03-10','微信预约','已到诊',12,'清淡饮食','健步走','万家鑫','建议监测血压并一个月后复查',15,'机构15样本C','510101197611090033',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(116,142,'2026-02-12','????','???',12,'????,??','??,??','???','????????????????',12,'??12??A','510101199003120011',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(117,142,'2026-01-15','????','???',12,'????','??,??','???','????????????????',12,'??12??A','510101199003120011',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(118,145,'2026-02-14','????','???',25,'????,??','??,????','???','????????????????',12,'??12??D','510101201405200044',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(119,147,'2026-03-11','????','???',25,'???,??','???,????','???','????????????????',12,'??12??F','510101199210180061',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(120,148,'2026-03-12','????','???',12,NULL,NULL,NULL,NULL,13,'??13??G','510101198412250072',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL),(121,149,'2026-03-12','????','???',25,NULL,NULL,NULL,NULL,15,'??15??H','510101197904090083','2026-03-11 19:20:00','????','APPROVED',NULL,NULL,NULL,0,NULL,NULL),(122,150,'2026-03-13','????','???',25,'????,?????','??,??','???','??????????????????',12,'??12??I','510101198907160094',NULL,NULL,'APPROVED',NULL,NULL,NULL,1,'2026-03-12 10:30:00','??????'),(123,151,'2026-03-13','????','???',12,NULL,NULL,NULL,NULL,13,'??13??J','510101196803020105',NULL,NULL,'APPROVED',NULL,NULL,NULL,0,NULL,NULL);
/*!40000 ALTER TABLE `t_order` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_ordersetting`
--

DROP TABLE IF EXISTS `t_ordersetting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_ordersetting` (
  `id` int NOT NULL AUTO_INCREMENT,
  `orderDate` date DEFAULT NULL COMMENT '约预日期',
  `number` int DEFAULT NULL COMMENT '可预约人数',
  `reservations` int DEFAULT NULL COMMENT '已预约人数',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=137 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_ordersetting`
--

LOCK TABLES `t_ordersetting` WRITE;
/*!40000 ALTER TABLE `t_ordersetting` DISABLE KEYS */;
INSERT INTO `t_ordersetting` VALUES (13,'2020-09-23',100,0),(14,'2020-09-24',200,0),(15,'2020-09-25',300,0),(16,'2020-09-26',200,1),(17,'2020-09-27',200,3),(18,'2020-09-28',200,0),(19,'2020-09-29',200,4),(20,'2020-09-30',200,6),(21,'2020-10-01',300,0),(22,'2020-10-02',600,0),(23,'2020-10-03',500,0),(24,'2020-10-04',500,0),(25,'2020-10-05',400,0),(26,'2020-10-06',300,0),(27,'2020-10-07',300,1),(28,'2020-10-08',300,0),(29,'2020-10-09',300,0),(30,'2020-10-10',200,0),(31,'2020-10-11',300,0),(32,'2020-10-12',200,0),(33,'2020-10-13',400,0),(34,'2020-10-14',800,0),(69,'2020-10-09',500,0),(70,'2020-10-14',300,0),(71,'2020-10-15',200,0),(72,'2020-10-16',300,0),(73,'2020-10-17',400,0),(74,'2021-06-30',9,0),(75,'2021-07-29',100,2),(76,'2021-07-30',1,0),(77,'2021-07-31',100,0),(78,'2021-08-01',101,0),(79,'2021-08-02',102,0),(80,'2021-08-03',103,0),(81,'2021-08-04',104,0),(82,'2021-08-05',105,0),(83,'2021-08-06',106,0),(84,'2021-08-07',107,0),(85,'2021-08-08',108,0),(86,'2021-08-09',109,0),(87,'2021-08-10',110,0),(88,'2021-08-11',111,0),(89,'2021-08-12',112,0),(90,'2021-08-13',113,0),(91,'2021-08-14',114,0),(92,'2021-08-15',115,0),(93,'2021-08-16',116,0),(94,'2021-08-17',117,0),(95,'2021-08-18',118,0),(96,'2021-08-19',50,0),(97,'2021-09-02',20,1),(98,'2021-12-04',12,0),(99,'2021-12-05',20,0),(100,'2021-12-06',20,1),(101,'2021-12-07',20,0),(102,'2021-12-08',100,1),(103,'2021-12-09',200,2),(104,'2021-12-10',11,1),(105,'2021-12-11',1,1),(106,'2021-12-29',1,1),(107,'2022-01-18',20,1),(108,'2022-03-09',200,0),(109,'2022-04-24',20,1),(110,'2022-05-07',10,1),(111,'2022-05-11',2,1),(112,'2022-05-12',2,1),(113,'2022-08-01',20,0),(114,'2022-06-28',10,0),(115,'2022-06-29',11,0),(116,'2022-06-30',12,0),(117,'2022-07-01',13,0),(118,'2022-07-02',14,0),(119,'2022-07-03',15,0),(120,'2022-07-04',16,0),(121,'2022-07-05',17,0),(122,'2022-07-06',18,0),(123,'2022-07-07',19,0),(124,'2022-07-08',20,0),(125,'2022-07-09',21,0),(126,'2022-07-10',22,0),(127,'2022-07-11',23,0),(128,'2022-07-12',24,0),(129,'2022-07-13',25,0),(130,'2022-07-14',26,0),(131,'2022-08-10',30,0),(132,'2022-08-11',121,0),(133,'2022-08-12',122,0),(134,'2022-08-13',123,0),(135,'2022-08-14',124,0),(136,'2022-08-15',125,0);
/*!40000 ALTER TABLE `t_ordersetting` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_people_class`
--

DROP TABLE IF EXISTS `t_people_class`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_people_class` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int NOT NULL COMMENT '会员ID',
  `statue` varchar(8) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '1' COMMENT '分类状态',
  `people` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '分类标签',
  `health_manager` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '健康管理师',
  `remark` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `updated_by` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'system' COMMENT '最后编辑人',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后编辑时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_member_id` (`member_id`) USING BTREE,
  CONSTRAINT `fk_people_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_people_class`
--

LOCK TABLES `t_people_class` WRITE;
/*!40000 ALTER TABLE `t_people_class` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_people_class` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_peopleclass`
--

DROP TABLE IF EXISTS `t_peopleclass`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_peopleclass` (
  `id` int NOT NULL AUTO_INCREMENT,
  `member_id` int DEFAULT NULL,
  `name` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_peopleclass`
--

LOCK TABLES `t_peopleclass` WRITE;
/*!40000 ALTER TABLE `t_peopleclass` DISABLE KEYS */;
INSERT INTO `t_peopleclass` VALUES (1,95,'高血压');
/*!40000 ALTER TABLE `t_peopleclass` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_permission`
--

DROP TABLE IF EXISTS `t_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_permission` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `keyword` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `description` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `cretime` date DEFAULT NULL,
  `station` char(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=68 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_permission`
--

LOCK TABLES `t_permission` WRITE;
/*!40000 ALTER TABLE `t_permission` DISABLE KEYS */;
INSERT INTO `t_permission` VALUES (1,'新增检查项','CHECKITEM_ADD',NULL,NULL,'1'),(2,'删除检查项','CHECKITEM_DELETE',NULL,NULL,'1'),(3,'编辑检查项','CHECKITEM_EDIT',NULL,NULL,'1'),(4,'查询检查项','CHECKITEM_QUERY',NULL,NULL,'1'),(5,'新增检查组','CHECKGROUP_ADD',NULL,NULL,'1'),(6,'删除检查组','CHECKGROUP_DELETE',NULL,NULL,'1'),(7,'编辑检查组','CHECKGROUP_EDIT',NULL,NULL,'1'),(8,'查询检查组','CHECKGROUP_QUERY',NULL,NULL,'1'),(9,'新增套餐','SETMEAL_ADD',NULL,NULL,'1'),(10,'删除套餐','SETMEAL_DELETE',NULL,NULL,'1'),(11,'编辑套餐','SETMEAL_EDIT',NULL,NULL,'1'),(12,'查询套餐','SETMEAL_QUERY',NULL,NULL,'1'),(13,'预约设置','ORDERSETTING',NULL,NULL,'1'),(14,'查看统计报表','REPORT_VIEW',NULL,NULL,'1'),(15,'新增菜单','MENU_ADD',NULL,NULL,'1'),(16,'删除菜单','MENU_DELETE',NULL,NULL,'1'),(17,'编辑菜单','MENU_EDIT',NULL,NULL,'1'),(18,'查询菜单','MENU_QUERY',NULL,NULL,'1'),(19,'新增角色','ROLE_ADD',NULL,NULL,'1'),(20,'删除角色','ROLE_DELETE',NULL,NULL,'1'),(21,'编辑角色','ROLE_EDIT',NULL,NULL,'1'),(22,'查询角色','ROLE_QUERY',NULL,NULL,'1'),(23,'新增用户','USER_ADD',NULL,NULL,'1'),(24,'删除用户','USER_DELETE',NULL,NULL,'1'),(25,'编辑用户','USER_EDIT',NULL,NULL,'1'),(26,'查询用户','USER_QUERY',NULL,NULL,'1'),(27,'初始化套餐','SETMEAL_INIT',NULL,NULL,'1'),(28,'初始化套餐','SETMEAL_INIT',NULL,NULL,'1'),(29,'预约模板下载','ORDER_DOWM',NULL,NULL,'1'),(30,'预约模板上传','ORDER_UPLOAD',NULL,NULL,'1'),(31,'查询会员','MEMBER_ADD',NULL,NULL,'1'),(32,'编辑会员','MEMBER_EDIT',NULL,NULL,'1'),(33,'删除会员','MEMBER_DELETE',NULL,NULL,'1'),(34,'查询会员','MEMBER_QUERY',NULL,NULL,'1'),(35,'会员模板下载','MEMBER_DOWN',NULL,NULL,'1'),(36,'新增体检机构','ADDRESS_ADD',NULL,NULL,'1'),(37,'查询体检机构','ADDRESS_QUERY',NULL,NULL,'1'),(38,'修改体检机构','ADDRESS_EDIT',NULL,NULL,'1'),(39,'删除体检机构','ADDRESS_DELETE',NULL,NULL,'1'),(40,'饮食库模板下载','FOOD_DOWN',NULL,NULL,'1'),(41,'饮食库模板上传','FOOD_UPLOAD',NULL,NULL,'1'),(42,'查询食物','FOOD_QUERY',NULL,NULL,'1'),(43,'新增食物','FOOD_ADD',NULL,NULL,'1'),(44,'修改食物','FOOD_EDIT',NULL,NULL,'1'),(45,'删除食物','FOOD_DELETE',NULL,NULL,'1'),(46,'运动库模板下载','SPORT_DOWN',NULL,NULL,'1'),(47,'运动库模板上传','SPORT_UPLOAD',NULL,NULL,'1'),(48,'新增运动','SPORT_ADD',NULL,NULL,'1'),(49,'修改运动','SPORT_EDIT',NULL,NULL,'1'),(50,'删除运动','SPORT_DELETE',NULL,NULL,'1'),(51,'查询运动','SPORT_QUERY',NULL,NULL,'1'),(52,'新增权限','PERMISSION_ADD',NULL,NULL,'1'),(53,'编辑权限','PERMISSION_EDIT',NULL,NULL,'1'),(54,'删除权限','PERMISSION_DELETE',NULL,NULL,'1'),(55,'查询权限','PERMISSION_QUERY',NULL,NULL,'1'),(60,'查询预约','ORDER_QUERY',NULL,NULL,'1'),(61,'添加预约','ORDER_ADD',NULL,NULL,'1'),(62,'编辑预约','ORDER_EDIT',NULL,NULL,'1'),(63,'删除预约','ORDER_DELETE',NULL,NULL,'1'),(64,'电话预约','ORDER_BY_TELEPHONE',NULL,NULL,'1'),(66,'查看健康干预','HEALTH_LOOK',NULL,NULL,'1'),(67,'新增健康干预','HEALTH_ADD',NULL,NULL,'1');
/*!40000 ALTER TABLE `t_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_prompt_template`
--

DROP TABLE IF EXISTS `t_prompt_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_prompt_template` (
  `id` int NOT NULL AUTO_INCREMENT,
  `code` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '模板编码（唯一）',
  `name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '模板名称',
  `scene` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'AI' COMMENT '场景',
  `system_tpl` varchar(2000) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'system 提示词模板',
  `user_tpl` varchar(2000) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'user 提示词模板',
  `enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用 0否 1是',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_prompt_code` (`code`) USING BTREE,
  KEY `idx_prompt_scene` (`scene`) USING BTREE,
  KEY `idx_prompt_enabled` (`enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_prompt_template`
--

LOCK TABLES `t_prompt_template` WRITE;
/*!40000 ALTER TABLE `t_prompt_template` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_prompt_template` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_report_interpretation`
--

DROP TABLE IF EXISTS `t_report_interpretation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_report_interpretation` (
  `id` int NOT NULL AUTO_INCREMENT,
  `report_id` int NOT NULL COMMENT '报告ID',
  `member_id` int NOT NULL COMMENT '会员ID',
  `manager_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '' COMMENT '解读人',
  `content` varchar(2000) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '' COMMENT '解读内容',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_interpretation_report` (`report_id`) USING BTREE,
  KEY `idx_interpretation_member_time` (`member_id`,`updated_time`) USING BTREE,
  CONSTRAINT `fk_interpretation_member` FOREIGN KEY (`member_id`) REFERENCES `t_member` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_interpretation_report` FOREIGN KEY (`report_id`) REFERENCES `t_health_report` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_report_interpretation`
--

LOCK TABLES `t_report_interpretation` WRITE;
/*!40000 ALTER TABLE `t_report_interpretation` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_report_interpretation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_report_interpretation_reply`
--

DROP TABLE IF EXISTS `t_report_interpretation_reply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_report_interpretation_reply` (
  `id` int NOT NULL AUTO_INCREMENT,
  `interpretation_id` int NOT NULL COMMENT '解读ID',
  `sender_role` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT 'MEMBER/MANAGER',
  `sender_name` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '发送人名称',
  `content` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '内容',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_reply_interpretation_time` (`interpretation_id`,`created_time`) USING BTREE,
  CONSTRAINT `fk_reply_interpretation` FOREIGN KEY (`interpretation_id`) REFERENCES `t_report_interpretation` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_report_interpretation_reply`
--

LOCK TABLES `t_report_interpretation_reply` WRITE;
/*!40000 ALTER TABLE `t_report_interpretation_reply` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_report_interpretation_reply` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_role`
--

DROP TABLE IF EXISTS `t_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_role` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `keyword` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `description` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_role`
--

LOCK TABLES `t_role` WRITE;
/*!40000 ALTER TABLE `t_role` DISABLE KEYS */;
INSERT INTO `t_role` VALUES (1,'系统管理员','ROLE_ADMIN',NULL),(7,'健康管理师','HEALTH_MANAGER','2'),(12,'1233','kkk',NULL),(14,'后台系统管理员','SYSTEMBK_MANAGER','后台系统管理员'),(15,'会员管理大师','MEMBER_MANAGER',NULL),(16,'推广大使','PROMONTION_MANAGER','体检机构管理'),(17,'数据管理师','DATA_ADMINISTRATOR','后台数据报表'),(18,'人事主管','H_R','人事牛皮'),(19,'健康管理员','HEALTHER_MANAGER','健康干预'),(20,'PERSON','LOOK_ALL','COMMON_EVERY'),(22,'讲师','CHENG',NULL),(23,'yy','yy','yy');
/*!40000 ALTER TABLE `t_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_role_menu`
--

DROP TABLE IF EXISTS `t_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_role_menu` (
  `role_id` int NOT NULL,
  `menu_id` int NOT NULL,
  PRIMARY KEY (`role_id`,`menu_id`) USING BTREE,
  KEY `FK_Reference_10` (`menu_id`) USING BTREE,
  CONSTRAINT `t_role_menu_ibfk_1` FOREIGN KEY (`menu_id`) REFERENCES `t_menu` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_role_menu_ibfk_2` FOREIGN KEY (`role_id`) REFERENCES `t_role` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_role_menu`
--

LOCK TABLES `t_role_menu` WRITE;
/*!40000 ALTER TABLE `t_role_menu` DISABLE KEYS */;
INSERT INTO `t_role_menu` VALUES (1,1),(3,1),(14,1),(15,1),(23,1),(1,2),(3,2),(14,2),(15,2),(23,2),(1,5),(3,5),(7,5),(14,5),(18,5),(19,5),(20,5),(23,5),(1,7),(3,7),(14,7),(19,7),(23,7),(1,8),(3,8),(7,8),(14,8),(19,8),(20,8),(23,8),(1,9),(3,9),(7,9),(14,9),(19,9),(20,9),(23,9),(1,10),(3,10),(7,10),(14,10),(19,10),(23,10),(1,13),(3,13),(14,13),(17,13),(20,13),(1,14),(3,14),(14,14),(17,14),(20,14),(1,15),(3,15),(14,15),(1,16),(3,16),(14,16),(1,17),(3,17),(14,17),(1,18),(3,18),(14,18),(1,19),(3,19),(14,19),(1,20),(3,20),(14,20),(17,20),(20,20),(1,21),(3,21),(14,21),(17,21),(20,21),(1,29),(3,29),(14,29),(18,29),(23,29),(1,30),(3,30),(7,30),(14,30),(19,30),(1,32),(3,32),(14,32),(16,32),(20,32),(23,32),(1,33),(3,33),(14,33),(16,33),(20,33),(23,33),(1,34),(3,34),(14,34),(16,34),(20,34),(23,34),(1,35),(3,35),(14,35),(1,36),(7,36),(14,36),(19,36),(20,36),(22,36),(23,36),(1,37),(7,37),(14,37),(19,37),(20,37),(23,37),(1,38),(7,38),(14,38),(19,38),(20,38),(23,38),(1,39),(14,39),(17,39),(20,39),(14,41),(1,42),(3,42),(14,42),(17,42),(20,42),(1,43),(3,43),(14,43),(17,43),(20,43),(1,44),(3,44),(14,44),(17,44),(20,44),(1,45),(3,45),(14,45),(17,45),(20,45);
/*!40000 ALTER TABLE `t_role_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_role_permission`
--

DROP TABLE IF EXISTS `t_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_role_permission` (
  `role_id` int NOT NULL,
  `permission_id` int NOT NULL,
  PRIMARY KEY (`role_id`,`permission_id`) USING BTREE,
  KEY `FK_Reference_12` (`permission_id`) USING BTREE,
  CONSTRAINT `t_role_permission_ibfk_1` FOREIGN KEY (`role_id`) REFERENCES `t_role` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_role_permission_ibfk_2` FOREIGN KEY (`permission_id`) REFERENCES `t_permission` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_role_permission`
--

LOCK TABLES `t_role_permission` WRITE;
/*!40000 ALTER TABLE `t_role_permission` DISABLE KEYS */;
INSERT INTO `t_role_permission` VALUES (1,1),(7,1),(14,1),(19,1),(23,1),(1,2),(7,2),(14,2),(19,2),(23,2),(1,3),(7,3),(14,3),(19,3),(23,3),(1,4),(7,4),(14,4),(19,4),(23,4),(1,5),(3,5),(7,5),(14,5),(19,5),(23,5),(1,6),(3,6),(14,6),(19,6),(23,6),(1,7),(3,7),(7,7),(14,7),(19,7),(23,7),(1,8),(3,8),(7,8),(14,8),(19,8),(23,8),(1,9),(3,9),(7,9),(14,9),(19,9),(23,9),(1,10),(3,10),(7,10),(14,10),(19,10),(23,10),(1,11),(3,11),(7,11),(14,11),(19,11),(23,11),(1,12),(3,12),(7,12),(14,12),(19,12),(23,12),(1,13),(3,13),(14,13),(23,13),(1,14),(3,14),(14,14),(17,14),(20,14),(1,15),(3,15),(14,15),(1,16),(3,16),(14,16),(1,17),(3,17),(14,17),(1,18),(3,18),(14,18),(1,19),(3,19),(14,19),(1,20),(3,20),(14,20),(1,21),(3,21),(14,21),(1,22),(3,22),(14,22),(1,23),(3,23),(14,23),(23,23),(1,24),(3,24),(14,24),(23,24),(1,25),(3,25),(14,25),(1,26),(3,26),(14,26),(23,26),(1,27),(3,27),(7,27),(14,27),(23,27),(1,28),(3,28),(7,28),(14,28),(19,28),(23,28),(1,29),(3,29),(14,29),(19,29),(23,29),(1,30),(3,30),(14,30),(19,30),(23,30),(1,31),(3,31),(14,31),(15,31),(23,31),(1,32),(3,32),(14,32),(15,32),(23,32),(1,33),(3,33),(14,33),(15,33),(23,33),(1,34),(3,34),(14,34),(15,34),(19,34),(23,34),(1,35),(3,35),(14,35),(15,35),(1,36),(3,36),(14,36),(16,36),(23,36),(1,37),(3,37),(14,37),(16,37),(23,37),(1,38),(3,38),(14,38),(16,38),(23,38),(1,39),(3,39),(14,39),(16,39),(23,39),(1,40),(3,40),(7,40),(14,40),(19,40),(1,41),(3,41),(7,41),(14,41),(19,41),(1,42),(3,42),(14,42),(19,42),(23,42),(1,43),(3,43),(7,43),(14,43),(19,43),(23,43),(1,44),(3,44),(7,44),(14,44),(19,44),(23,44),(1,45),(3,45),(7,45),(14,45),(19,45),(23,45),(1,46),(3,46),(7,46),(14,46),(19,46),(1,47),(3,47),(7,47),(14,47),(19,47),(1,48),(3,48),(7,48),(14,48),(19,48),(23,48),(1,49),(3,49),(7,49),(14,49),(19,49),(23,49),(1,50),(3,50),(7,50),(14,50),(19,50),(23,50),(1,51),(3,51),(7,51),(14,51),(19,51),(23,51),(1,52),(3,52),(14,52),(1,53),(3,53),(14,53),(1,54),(3,54),(14,54),(1,55),(3,55),(14,55),(1,60),(3,60),(14,60),(18,60),(19,60),(23,60),(1,61),(3,61),(14,61),(18,61),(23,61),(1,62),(3,62),(7,62),(14,62),(18,62),(1,63),(3,63),(14,63),(18,63),(23,63),(1,64),(3,64),(14,64),(18,64),(1,66),(3,66),(7,66),(14,66),(19,66),(1,67),(3,67),(7,67),(14,67),(19,67);
/*!40000 ALTER TABLE `t_role_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_scheme`
--

DROP TABLE IF EXISTS `t_scheme`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_scheme` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT 'd',
  `title` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `keyword` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `people` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `goal` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `statue` int DEFAULT NULL,
  `remarks` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_scheme`
--

LOCK TABLES `t_scheme` WRITE;
/*!40000 ALTER TABLE `t_scheme` DISABLE KEYS */;
INSERT INTO `t_scheme` VALUES (2,'高血脂干预方案','高血脂','中度肥胖','吃低糖食物',2,'注意饮食和运动'),(3,'高血糖干预方案','高血糖','中度肥胖','吃低糖食物',2,'注意饮食和运动');
/*!40000 ALTER TABLE `t_scheme` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_scheme_food_sport`
--

DROP TABLE IF EXISTS `t_scheme_food_sport`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_scheme_food_sport` (
  `id` int NOT NULL DEFAULT '0',
  `food_id` int NOT NULL DEFAULT '0',
  `sport_id` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`,`food_id`,`sport_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_scheme_food_sport`
--

LOCK TABLES `t_scheme_food_sport` WRITE;
/*!40000 ALTER TABLE `t_scheme_food_sport` DISABLE KEYS */;
INSERT INTO `t_scheme_food_sport` VALUES (2,1,1),(2,1,2);
/*!40000 ALTER TABLE `t_scheme_food_sport` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_sensitive_word`
--

DROP TABLE IF EXISTS `t_sensitive_word`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_sensitive_word` (
  `id` int NOT NULL AUTO_INCREMENT,
  `word` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '敏感词',
  `level` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT 'BLOCK' COMMENT 'BLOCK/MASK',
  `enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用 0否 1是',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_sensitive_word` (`word`) USING BTREE,
  KEY `idx_sensitive_enabled` (`enabled`) USING BTREE,
  KEY `idx_sensitive_level` (`level`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_sensitive_word`
--

LOCK TABLES `t_sensitive_word` WRITE;
/*!40000 ALTER TABLE `t_sensitive_word` DISABLE KEYS */;
/*!40000 ALTER TABLE `t_sensitive_word` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_setmeal`
--

DROP TABLE IF EXISTS `t_setmeal`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_setmeal` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `code` varchar(8) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `helpCode` varchar(16) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sex` char(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `age` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `price` float DEFAULT NULL,
  `remark` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `attention` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `img` varchar(128) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_setmeal`
--

LOCK TABLES `t_setmeal` WRITE;
/*!40000 ALTER TABLE `t_setmeal` DISABLE KEYS */;
INSERT INTO `t_setmeal` VALUES (12,'入职无忧体检套餐（男女通用）','0001','RZTJ','0','18-60',358,'入职体检套餐','','82cabff4-d075-4c79-96fc-4e799b7434990.jpg'),(25,'COVID-19检测','111','3','0','3~75',30,'COVID-19检测','无','d7794947-4209-4be0-be4a-4962f04f23b49.jpg'),(26,'11','11',NULL,NULL,NULL,NULL,NULL,NULL,'54c8eb7a-9011-4dac-aeae-f67683f0a4c3b.jpg'),(27,'11','11',NULL,NULL,NULL,NULL,NULL,NULL,'54c8eb7a-9011-4dac-aeae-f67683f0a4c3b.jpg');
/*!40000 ALTER TABLE `t_setmeal` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_setmeal_checkgroup`
--

DROP TABLE IF EXISTS `t_setmeal_checkgroup`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_setmeal_checkgroup` (
  `setmeal_id` int NOT NULL DEFAULT '0',
  `checkgroup_id` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`setmeal_id`,`checkgroup_id`) USING BTREE,
  KEY `checkgroup_key` (`checkgroup_id`) USING BTREE,
  CONSTRAINT `t_setmeal_checkgroup_ibfk_1` FOREIGN KEY (`checkgroup_id`) REFERENCES `t_checkgroup` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_setmeal_checkgroup_ibfk_2` FOREIGN KEY (`setmeal_id`) REFERENCES `t_setmeal` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_setmeal_checkgroup`
--

LOCK TABLES `t_setmeal_checkgroup` WRITE;
/*!40000 ALTER TABLE `t_setmeal_checkgroup` DISABLE KEYS */;
INSERT INTO `t_setmeal_checkgroup` VALUES (12,5),(25,5),(26,5),(27,5),(12,6),(25,6),(26,6),(27,6),(12,7),(25,7),(12,9),(25,9),(12,10),(25,10),(12,11);
/*!40000 ALTER TABLE `t_setmeal_checkgroup` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_sport`
--

DROP TABLE IF EXISTS `t_sport`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_sport` (
  `id` int NOT NULL AUTO_INCREMENT,
  `helpCode` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sportname` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `number` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sporttime` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_sport`
--

LOCK TABLES `t_sport` WRITE;
/*!40000 ALTER TABLE `t_sport` DISABLE KEYS */;
INSERT INTO `t_sport` VALUES (1,'YD3108','背部拉伸','3-5次/周','30-60分钟/次'),(2,'YD3107','碾压脊柱','1-2次/周','30-60分钟/次'),(3,'YD3106','扭转脊柱的坐位拉伸','3-5次','30-60分钟/次'),(4,'YD3105','跑步','每天一次','每次半个小时');
/*!40000 ALTER TABLE `t_sport` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_syslog`
--

DROP TABLE IF EXISTS `t_syslog`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_syslog` (
  `id` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL,
  `username` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `consumerName` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `visitTime` date DEFAULT NULL,
  `visit_timestr` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `ip` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `url` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `executionTime` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `method` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_syslog`
--

LOCK TABLES `t_syslog` WRITE;
/*!40000 ALTER TABLE `t_syslog` DISABLE KEYS */;
INSERT INTO `t_syslog` VALUES ('0014db01-ca0a-4a7d-8161-d925ceeda68b','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','4','[类]com.healthboot.controller.UserController[方法]getUsername'),('001fbf14-1b48-4f99-90d9-10ce8cc7d8f0','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','395','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('00918972-ac55-41f2-bd89-a64bc4923a8b','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','133','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('00b595e9-9362-4148-ba32-c084c449cbb8','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','12','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('011566ed-f705-4762-8d17-ea45b2e3e849','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','248','[类]com.healthboot.controller.AddressController[方法]findAll'),('0167f149-176c-4a6f-8bf5-d81574aa2b59','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','146','[类]com.healthboot.controller.MemberController[方法]findPage'),('016edd65-b921-4cff-b08f-bf3ca893949c','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','2','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('0202b66d-4e9f-4de9-8cc4-8d19d86cb052','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','1792','[类]com.healthboot.controller.SetmealController[方法]findPage'),('0207fd8e-dcd9-4f6a-ac18-a81132a46561','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','97','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('022c28b5-973e-4356-93c0-7b2f214bccb5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/followup_task/myList','27','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('02494e68-ac9d-46c7-808d-db57e9acd08d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/intervention_control/findPage','86','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('0257170c-2afd-4f3a-8b2e-86300680986f','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/spuLog/findAll','83','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('027e270c-f64e-475a-98c3-67a36f827247','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','193','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('02c4e635-2c17-426c-935a-053570573c4d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/food/findPage','20','[类]com.healthboot.controller.FoodController[方法]findPage'),('02c92944-f6ac-4171-82b2-326c10dde3a1','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','26','[类]com.healthboot.controller.UserController[方法]getUsername'),('02ca39b1-f8f7-467e-9db6-039204a55f24','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','1139','[类]com.healthboot.controller.UserController[方法]quit'),('0327fd8f-ba0d-44d3-b591-834f652c19e7','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','9','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('03d458f4-3451-47f2-8724-a280e68cb441','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('056ca4ac-5217-4a58-b2d2-746ba77e72ff','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','32','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('05df1bba-a20e-43e6-825b-aae2d1212c45','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','349','[类]com.healthboot.controller.AddressController[方法]findPage'),('05f67c24-c7d3-4aa5-98a7-98116e632303','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','20','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('06258f85-0658-4b80-915f-df6a2b00c838','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','10','[类]com.healthboot.controller.UserController[方法]findPage'),('06a45b92-607c-430a-9902-21258a9053eb','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','262','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('06fc9914-f9fe-4052-bef9-7fc269f3ed85','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397829','[类]com.healthboot.controller.AddressController[方法]findAll'),('074a8ed2-3d01-4cf6-b741-1cf6c6090e0b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('078b00a1-e5f7-43c5-94e3-02a3a1232eda','admin','pighome','2026-03-15',NULL,'127.0.0.1','/notification/log/list','13','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('07c6c0bf-dca9-4be8-a3d9-c2c8fa978a4b','admin','pighome','2026-03-16',NULL,'127.0.0.1','/advice/audit/list','56','[类]com.healthboot.controller.AdviceController[方法]auditList'),('084ff5d2-33d9-462d-845b-db787057d0d9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','180','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('08b6398c-772d-4240-b37a-aa4b8c8607d2','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/metrics','9','[类]com.healthboot.controller.ReportController[方法]healthReportMetrics'),('08f250dc-a8e1-41b4-bb89-2ee0f99f08e5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','25','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('094010ce-2737-4594-9b92-67ade282815b','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('09ae5487-dd7a-4858-af5b-878ddc090460','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findCheckitemIdsByCheckgroupId.do','126','[类]com.healthboot.controller.CheckGroupController[方法]findCheckitemIdsByCheckgroupId'),('0a2adcb5-4ef3-4954-b779-c61f2419e61f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','404','[类]com.healthboot.controller.AddressController[方法]findPage'),('0a755e5e-6aed-4ed6-8e62-308e5bc52440','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','6','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('0b89c9f6-8672-4324-9552-44cbd6a5c57c','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','874','[类]com.healthboot.controller.UserController[方法]getUsername'),('0bbaf33f-8a11-4d2e-83ef-733b19823279','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','8','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('0c17dc67-6706-4f70-a83c-9a1b7bd705e5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findPage','171','[类]com.healthboot.controller.AddressController[方法]findPage'),('0c5ff6e2-4e21-4ca6-ae7f-ddc82c9a37e0','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','113','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('0cbbdafa-a37a-44bb-918d-57c7d78839b7','admin','pighome','2026-03-16',NULL,'127.0.0.1','/sport/findPage','22','[类]com.healthboot.controller.SportController[方法]findPage'),('0cc9944f-a4e6-4936-b095-691042fb82e0','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findIdInMiddleTable','110','[类]com.healthboot.controller.SetmealController[方法]findIdInMiddleTable'),('0d451457-7ff3-469a-a46e-e8efc8920720','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','178','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('0d572db0-d894-482f-9b83-cbae97ebb99a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','8','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('0d7806a3-1d57-4dde-840c-292ddf0c90f1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','32','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('0d8d3681-aa5c-4925-b3bc-ba72e10a747c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkgroup/findPage','36','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('0d94659d-4b86-40f9-8ce5-56c573fea0b3','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','438','[类]com.healthboot.controller.RoleController[方法]findPage'),('0da28baf-05d6-4c67-872e-5809ff110a93','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','222','[类]com.healthboot.controller.SetmealController[方法]findPage'),('0e362d76-9c63-4d05-b185-520f1058694f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findAll','6','[类]com.healthboot.controller.AddressController[方法]findAll'),('0e6efb99-fe17-4f52-a73f-2a99a11276ac','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','136','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('0e7ce94d-bc78-4c04-ae38-20beced615cd','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/food/findPage','431','[类]com.healthboot.controller.FoodController[方法]findPage'),('0e955528-f3d6-49f4-95bd-60acf6188217','admin','pighome','2026-03-15',NULL,'127.0.0.1','/notification/log/list','13','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('0f2d9090-5ad2-46e9-8a99-52340901526d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','398','[类]com.healthboot.controller.SportController[方法]findPage'),('0f7f9e12-e215-4fad-9daf-9aed1e1c9a80','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','144','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('0f98a6f8-7cb7-4311-8186-53fdb825b412','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getAllMenus','257','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('0fb0da82-a579-4a32-bf90-09e41bd301b2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','1503','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('102d8c38-01e0-4c54-a6dd-f9e53cd860f2','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','122','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('10371ec3-6527-491f-bd66-7536a28da705','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','533','[类]com.healthboot.controller.UserController[方法]quit'),('10e3c950-83b0-4aee-9ba9-9944fd39b73d','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','9','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('11675489-a909-4b0a-b22a-59584cb72e66','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','40','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('11682df5-5157-4367-ba95-934668305270','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','32','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('117b23f2-5edc-4369-ae06-ce9bea1a837d','admin','pighome','2026-03-15',NULL,'127.0.0.1','/followup_task/myList','73','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('11ab5bcc-fff0-4696-a732-785d68b43fd5','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllPermission','2402','[类]com.healthboot.controller.RoleController[方法]findAllPermission'),('11c9b23a-3731-4e9d-a414-5d1f019cbc32','admin','pighome','2026-03-15',NULL,'127.0.0.1','/address/findAll','5','[类]com.healthboot.controller.AddressController[方法]findAll'),('121f5a33-8b5c-4c50-84ad-4fb1d015955b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','31','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('128fde1b-a6c5-4704-8bdc-6a6a6f28a895','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','25','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('12a781b1-1144-411c-890b-2f254b2f2294','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','250','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('12b455b7-12f4-4edf-bb8c-f2e12526f931','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','1','[类]com.healthboot.controller.UserController[方法]getUsername'),('12f387cc-9860-40d0-8028-1dacf07e1892','admin','pighome','2026-03-14',NULL,'127.0.0.1','/role/findPage','13','[类]com.healthboot.controller.RoleController[方法]findPage'),('1335a481-c814-4849-9641-60b888db44bf','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','781','[类]com.healthboot.controller.UserController[方法]getUsername'),('1383203a-1169-436b-bd04-c3859059ffd6','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('143a457c-3408-40cf-b4db-065df12c8f24','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','9','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('14bbb1d1-7e43-40c3-8b38-09b0460232ca','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/department/all','4','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('14c6b999-28f0-47ca-8c7b-dd47c82e6630','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getBusinessReportData','387','[类]com.healthboot.controller.ReportController[方法]getBusinessReportData'),('14cb71c5-1828-4326-8231-3e56350ebce9','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('14f915c7-a0a3-47dc-b92c-7ae50ab7c2a5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/upload','994','[类]com.healthboot.controller.AddressController[方法]upload'),('15ede8fd-7182-416f-a8bd-16872ab66480','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','63','[类]com.healthboot.controller.UserController[方法]getUsername'),('15f9d535-b98d-4793-9899-e3dd6dd94b91','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/findAllRoles','95','[类]com.healthboot.controller.UserController[方法]findAllRoles'),('165937d2-6f82-49ec-b1c1-36f0351eeef8','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','8','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('16e72253-f0b5-4166-8a74-4732f2d7925b','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','131','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('16eafcac-87de-4271-ae97-7010182ce4b1','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','186','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('1711a100-908a-49fe-9286-acadb3f9d94f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','127','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('1722dcb4-f65f-4b18-a88d-82e7d972fe7a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','338','[类]com.healthboot.controller.SportController[方法]findPage'),('17f23faa-10cf-477f-af9b-3d944fe95728','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/upload','8439','[类]com.healthboot.controller.AddressController[方法]upload'),('181043c6-1246-4d96-93af-eccc6c707266','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','121','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('193e4c08-8902-43ee-a233-d25c027e1ddc','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/getMemberReport','14','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('19aa118e-5b30-4055-ac8f-991d33337fbe','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','358','[类]com.healthboot.controller.AddressController[方法]findAll'),('1a5c6b94-ac3b-4a84-88d1-549196d21a6f','admin','pighome','2026-03-15',NULL,'127.0.0.1','/user/getUsername','4','[类]com.healthboot.controller.UserController[方法]getUsername'),('1a6f0ed8-c136-42a5-b8e0-69c0a0b843d3','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('1a71ecf0-665b-46bf-81d0-b88c50075393','admin','pighome','2026-03-15',NULL,'127.0.0.1','/sport/findPage','14','[类]com.healthboot.controller.SportController[方法]findPage'),('1a72f353-a5f4-4230-8076-c918e77a111a','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','0','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('1b691db1-e743-4963-95ef-d952cb573f53','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','845','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('1b85fa77-31c3-4fe1-bed5-b6caeff460c1','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('1bacf2ae-be31-422e-9bb3-f7e86dece14e','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','783','[类]com.healthboot.controller.UserController[方法]getUsername'),('1bee15fc-aa72-4b46-88be-df9b388209bb','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','431','[类]com.healthboot.controller.AddressController[方法]findPage'),('1c6fc28b-3257-460e-8233-4f1bc1369290','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('1c76762e-5253-4bce-aa5a-323154c1f497','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','123','[类]com.healthboot.controller.CheckitemController[方法]add'),('1c874aa2-f9cc-4a05-82ab-ed771da93bbc','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','630','[类]com.healthboot.controller.MemberController[方法]findPage'),('1cca62d5-46a4-457f-b06a-a81b02c09415','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','121','[类]com.healthboot.controller.CheckitemController[方法]add'),('1d6c51dd-4b99-49b5-ace2-2c6f9c23a4f2','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','78','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('1e3c4cac-9f44-4693-b78b-c042b34c5e15','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitem/findAll.do','103','[类]com.healthboot.controller.CheckitemController[方法]findAll'),('1e676e66-7dee-44d3-8b80-1329527b74a4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/food/findPage','49','[类]com.healthboot.controller.FoodController[方法]findPage'),('1e6fc4a4-d57b-4fc9-b644-c6276540e395','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397759','[类]com.healthboot.controller.AddressController[方法]findAll'),('1e7b46ed-ad9c-40ab-bb72-700f3d143a1a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','745','[类]com.healthboot.controller.UserController[方法]getUsername'),('1f515637-6835-4f2e-80a9-7934dd68de69','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','85','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('1fef0e5a-a4f7-4739-bee7-a2d207ccffd4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/managerWorkload','18','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('20001689-dfb5-4c3a-8742-65c60444c507','admin','pighome','2026-03-16',NULL,'127.0.0.1','/order/findLookedPage','27','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('20255f51-8202-40a5-b6e2-fea315ef825c','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/role/findPage','244','[类]com.healthboot.controller.RoleController[方法]findPage'),('2099b14d-680f-4d76-a0ff-7283acd85af1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/log/list','52','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('2140bc17-f39f-473d-aecf-3591df61c12c','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','241','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('215125f5-4571-4dd8-8c86-b46839adf70d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','4','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('21fcbb2f-b1b1-4020-b2ca-8c686f4158a6','admin','pighome','2026-03-16',NULL,'127.0.0.1','/spuLog/findAll','37','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('2212c30e-e756-4151-a05b-f17fb18f3c69','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','15','[类]com.healthboot.controller.UserController[方法]findPage'),('229b44e0-36ca-43f0-b168-f665c5f93907','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','149','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('237aef51-bf4f-478f-85b7-9fc7a510d1e9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','270','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('237f60e5-24bb-491e-ba95-63bd9da7efab','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','109','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('23de2143-3e0d-4d9f-b3ed-88cd5d4a6308','admin','pighome','2026-03-15',NULL,'127.0.0.1','/scheme/findPage','11','[类]com.healthboot.controller.SchemeController[方法]findPage'),('23f79841-0ac0-49c6-a6d5-b00492ecbf32','admin','pighome','2026-03-15',NULL,'127.0.0.1','/user/getAllMenus','3','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('24059946-0a89-4442-be91-abc2d57b9d19','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','129','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('2426d39a-73d6-4904-8817-0895735e8a2a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','1145','[类]com.healthboot.controller.AddressController[方法]findPage'),('2433628d-90d2-42cf-bec4-f41c9a1f0349','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','11','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('243ba139-0b48-4781-945c-0b97988c14c2','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','1099','[类]com.healthboot.controller.UserController[方法]quit'),('243dbafd-a6f5-4602-8f6e-83cfdea006cc','admin','pighome','2026-03-15',NULL,'127.0.0.1','/user/getAllMenus','233','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('24560d9c-a19c-4d5e-8a15-e64fe4c71c73','admin','pighome','2026-03-15',NULL,'127.0.0.1','/followup_task/myList','15','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('24ccb0f3-4f9a-42e2-81f5-c8af0d479eb7','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findUpdate','314','[类]com.healthboot.controller.AddressController[方法]findUpdate'),('24dc656b-9a28-44cb-a0f2-b485fe5f79ee','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','81','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('252a4707-3e7f-4d6e-b873-04736f8f1042','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findPage','495','[类]com.healthboot.controller.AddressController[方法]findPage'),('252afdee-ce52-4686-9c09-05a610a0091a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','18','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('2548c48f-5dba-4373-b7c6-93326d1ef332','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('25923d52-bcc4-48a0-92b4-b756e8844eb1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','26','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('25b8aef9-3122-435e-a723-017774a89277','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','246','[类]com.healthboot.controller.MemberController[方法]findPage'),('25e252cb-819b-4841-8662-629099f73549','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','396129','[类]com.healthboot.controller.AddressController[方法]findAll'),('261a62f1-76a7-473f-be34-f5c5247a52ca','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmealupload','3128','[类]com.healthboot.controller.SetmealController[方法]upload'),('261f7b66-1460-4fde-8f0a-d27332ecf3ae','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('262d534d-8324-435f-b4ef-b4c695872637','admin','pighome','2026-03-15',NULL,'127.0.0.1','/setting/list','9','[类]com.healthboot.controller.SystemSettingController[方法]list'),('264bcf7b-b8da-46d1-babc-42f8bf264ee1','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','146','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('264d634c-6751-40d7-affd-5689dc7bfaa1','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','2425','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('26a6539e-8500-4dd0-8a07-5cc105708a66','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('26b75248-6dc5-49ef-8a73-3d7d66fc49c1','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','341','[类]com.healthboot.controller.AddressController[方法]findPage'),('27b13e5f-a145-4cf4-8077-48dd4436aaca','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','9','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('28ad8f40-36b3-4a19-abf5-a03c3527f2b3','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findPage','532','[类]com.healthboot.controller.RoleController[方法]findPage'),('2a1c7b78-f89e-441e-9a4c-88f3c8e99ad8','admin','pighome','2026-03-14',NULL,'127.0.0.1','/role/findPage','17','[类]com.healthboot.controller.RoleController[方法]findPage'),('2a2ff876-d517-453f-9b4e-50f315ee0acf','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','91','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('2a6ce506-206f-4443-9c7e-5d60bbe4d21e','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findPage','143','[类]com.healthboot.controller.UserController[方法]findPage'),('2a8dd294-b061-4438-801a-7ec410fe93c7','admin','pighome','2026-03-16',NULL,'127.0.0.1','/peopleclass/findPage','18','[类]com.healthboot.controller.PeopleClassController[方法]findPage'),('2acbf5fe-16a5-4d64-b38d-471ec0835143','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','152','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('2b1551bf-6450-433f-87d0-3210198260bc','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ai/governance/sensitive/list','9','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('2b5bb78a-870a-47cf-9780-4227557a93b6','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','124','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('2b873cdb-2608-4f06-a415-33449192952d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/editOrderSettingByDate','2722','[类]com.healthboot.controller.OrderSettingController[方法]editOrderSettingByDate'),('2ba3a261-fca1-466c-b553-a50c6157a4ee','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397182','[类]com.healthboot.controller.AddressController[方法]findAll'),('2bcaa81a-814d-4a14-a155-e3e7a168af7e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/edit','546','[类]com.healthboot.controller.AddressController[方法]edit'),('2bcb4786-929a-4fd3-a248-635a4b0bd49d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/spuLog/findAll','14','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('2bd04150-6d5a-49ac-bfdf-823fce6ee5be','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/food/findPage','616','[类]com.healthboot.controller.FoodController[方法]findPage'),('2bdcd586-a43a-4a62-a890-c9fd9084c19d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','141','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('2c14e74e-32c5-4ceb-91e9-bb56aeafc62d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','1188','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('2c789b4d-31d2-49d5-9fc0-8bbefc0a11b3','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','2981','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('2c9cc4c3-cc43-43c8-8bb5-2bd25b962fba','admin','pighome','2026-03-16',NULL,'127.0.0.1','/scheme/findPage','21','[类]com.healthboot.controller.SchemeController[方法]findPage'),('2caa6191-ddd8-439d-8422-6c65046fcd0f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/intervention_control/findPage','30','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('2cfd05f3-46da-47ae-856a-bf57e4d50d1e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','189','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('2d938a47-0f79-40ad-b65b-ef4512cf223b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','380','[类]com.healthboot.controller.AddressController[方法]findPage'),('2dfd14f9-9260-425b-a7aa-31398076dccd','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','1354','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('2e10a466-d3e1-4fc7-a589-fef0c10d00ff','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','357','[类]com.healthboot.controller.AddressController[方法]findPage'),('2e215e51-22b4-4487-a1a8-722021b969e2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findPage','107','[类]com.healthboot.controller.AddressController[方法]findPage'),('2e566a9e-9790-4673-afd7-c170e2ff0a9e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','153','[类]com.healthboot.controller.MemberController[方法]findPage'),('2e5da4df-c2ff-47d7-b2f1-d3a16ca30727','admin','pighome','2026-03-16',NULL,'127.0.0.1','/spuLog/findAll','19','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('2e77f4b3-c73e-4fbf-a813-6f6ac928d81c','admin','pighome','2026-03-15',NULL,'127.0.0.1','/notification/template/list','5','[类]com.healthboot.controller.NotificationController[方法]templateList'),('2eb41774-9614-40f0-a4f5-9aa8ae5d77ab','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','402','[类]com.healthboot.controller.AddressController[方法]findPage'),('2eb68213-5707-4cf5-8d5b-ec71892f9e7b','admin','pighome','2026-03-16',NULL,'127.0.0.1','/advice/audit/list','18','[类]com.healthboot.controller.AdviceController[方法]auditList'),('2efbb654-a566-4793-9d7a-75996ea0b6db','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','978','[类]com.healthboot.controller.MemberController[方法]findPage'),('2f30ef7b-6084-4027-956b-12ad4fdac98b','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/getMemberReport','10','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('2f565ac8-15dc-41a0-bc0a-7d647dda3b87','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/edit','8328','[类]com.healthboot.controller.RoleController[方法]edit'),('2f986853-cf8e-4d12-83a6-f7cff42212cb','admin','pighome','2026-03-16',NULL,'127.0.0.1','/food/findPage','52','[类]com.healthboot.controller.FoodController[方法]findPage'),('3014fd16-4022-4790-a093-6bf741a431d4','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','175','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('30214319-f905-4327-b0df-57bbccd01630','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','6','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('3056a137-68c8-456f-9026-f71c3f9a6342','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getPerosnCount','6','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('3244d8e1-2f53-45d4-9bbd-e5f85698e320','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findAll','506','[类]com.healthboot.controller.AddressController[方法]findAll'),('324766b0-b43f-4b7e-b794-1b2177d09dc8','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','414','[类]com.healthboot.controller.FoodController[方法]findPage'),('33054a33-c1c7-498e-a451-434194ee4e39','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','93','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('333590dd-5322-4959-a21a-3d17e8be378a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','11','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('334e3f35-dc18-42ff-ac0a-9d3090fe71e4','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','5','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('33598470-f767-4bcd-89ef-48582c23b92a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/prompt/list','21','[类]com.healthboot.controller.AiGovernanceController[方法]promptList'),('33625985-bce8-4043-abe3-82be94222513','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','20','[类]com.healthboot.controller.UserController[方法]findPage'),('33a1c8a5-110f-4a97-aeef-9e73c5dca132','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','851','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('33e846c0-d4af-4895-8d6d-ae9f5d69ae75','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','2236','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('340f0a4f-c28d-47f2-bcba-6898db5fd3e0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkitemfindPage','27','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('3493ab8b-f46b-41d5-aed2-fd8ab8054973','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','935','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('350c2c0c-1989-4f53-84bd-18638f908654','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','371','[类]com.healthboot.controller.AddressController[方法]findPage'),('3521b1d1-56bb-44f7-8fd5-83ae450b9dd9','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','4665','[类]com.healthboot.controller.AddressController[方法]findAll'),('3547bcef-a9e9-43cb-bb32-8b37e03992b5','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','113','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('35c03c9a-3119-439a-8b4f-fc24a502dd58','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','237','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('35ed965e-76f0-4a81-b3b3-a3698243e4ad','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findHealthManager','39','[类]com.healthboot.controller.MemberController[方法]findHealthManager'),('363a8613-a98a-4626-ad7b-eb74d646340c','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','233','[类]com.healthboot.controller.MemberController[方法]findPage'),('37026912-62ef-4f06-8aa0-a94d3a28f804','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/metrics','41','[类]com.healthboot.controller.ReportController[方法]healthReportMetrics'),('370de59c-0072-43a7-acd1-3fecbfc25eb4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/consult/manager/sessions','18','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('37a76888-989f-47b1-b30c-dbe354fb787d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','113','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('37eb7db0-b0c8-48aa-bf13-ca29582dc39d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397620','[类]com.healthboot.controller.AddressController[方法]findAll'),('381c9e61-bb64-4ac4-99f6-21b61a2c0e81','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','123','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('3840e321-351d-4818-8561-e168fe0d87d9','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/findPage','543','[类]com.healthboot.controller.UserController[方法]findPage'),('3845c209-9f1d-43c2-bf5d-7f1d452f6eb4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/sport/findPage','31','[类]com.healthboot.controller.SportController[方法]findPage'),('38a88652-c001-41cc-89a6-d74677d86ac9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','82','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('38d08c96-92ad-4c35-9565-0186f305ef52','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','127','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('390e6f69-de0b-49da-90ae-8304dd2d5e3f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','8','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('3957b794-4f9b-44a0-95e2-604d5a78167d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getPerosnCount','12','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('396baa12-5d42-41ec-b89e-48535bbc8c69','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','4','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('3997b1c7-e3d1-46c9-9a99-604c4176e54d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','132','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('399ea1ef-f7e5-4aff-98ee-470cbed38708','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findAllPermission','587','[类]com.healthboot.controller.RoleController[方法]findAllPermission'),('39bf0cb2-5b6b-4fce-8215-e5bfb3b6ae28','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','129','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('3a22f9e0-f736-4fbc-80e3-08c04454569a','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','4','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('3a24da64-6f7c-4d7c-be69-c78301a19039','admin','pighome','2026-03-14',NULL,'127.0.0.1','/permission/findPage','52','[类]com.healthboot.controller.PermissionController[方法]findPage'),('3a5c75df-3d99-4a52-85c9-05ac769726c3','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findAll','425','[类]com.healthboot.controller.AddressController[方法]findAll'),('3a7423ea-ec5b-4ca9-af5f-d34fef8b3ea9','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findMenuIdByrid','319','[类]com.healthboot.controller.RoleController[方法]findMenuIdByrid'),('3a942b18-c062-415c-8100-58cb4d08e61c','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','143','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('3b2e7ef8-64cd-4a0d-a396-75535b0a0134','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ai/governance/sensitive/list','11','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('3b61f203-2c4c-4cc4-afe4-6acc27ea6e10','admin','pighome','2026-03-16',NULL,'127.0.0.1','/scheme/findPage','21','[类]com.healthboot.controller.SchemeController[方法]findPage'),('3b666342-79c4-436a-bc63-977142d15414','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','14','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('3bbe52f3-b1e0-45aa-b3ca-797e82379c84','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','8','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('3c17d8b7-e89f-4a42-8f9e-1935fd42fb47','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberAgeReport','10','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('3c25f9b8-cec1-4547-92f5-ce5ab7f42b1d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','398179','[类]com.healthboot.controller.AddressController[方法]findAll'),('3c378c8e-6d89-4c37-9023-a5f656eb42e5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','153','[类]com.healthboot.controller.MemberController[方法]findPage'),('3c4b105c-7615-4656-9f7b-a9662cdfa269','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','115','[类]com.healthboot.controller.SetmealController[方法]findPage'),('3c7ad507-0fe3-4704-80f7-edfa0471d0c3','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','163','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('3c82da78-3262-45d0-baf1-2ed41879498b','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','237','[类]com.healthboot.controller.MemberController[方法]findPage'),('3ca9595e-5357-469e-a894-e2b86f1fd55f','admin','pighome','2026-03-15',NULL,'127.0.0.1','/intervention_control/findPage','31','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('3cca261d-cdb3-4d3e-bf8e-49915ec96b9a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','166','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('3d5bdfda-4645-492f-b2a6-224ab066b754','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','370','[类]com.healthboot.controller.RoleController[方法]findPage'),('3d6b2127-cfad-4787-af88-c62ebf399fbc','admin','pighome','2026-03-16',NULL,'127.0.0.1','/consult/manager/sessions','24','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('3dac8d31-0dc7-44a4-9f6b-fafccbbcc571','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','15','[类]com.healthboot.controller.UserController[方法]findPage'),('3db32c0e-e4e0-426b-9eb0-c11fe3a85886','admin','pighome','2026-03-16',NULL,'127.0.0.1','/followup_task/myList','41','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('3df19183-b01f-4fd7-a1fe-cfb06f5f163c','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','197','[类]com.healthboot.controller.SetmealController[方法]findPage'),('3e8b1f53-261d-4688-b0ad-f45b9ed5c907','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','3','[类]com.healthboot.controller.UserController[方法]getUsername'),('3eb7624e-68ec-4171-8ab4-251cf96cecc6','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/user/findPage','75','[类]com.healthboot.controller.UserController[方法]findPage'),('3efeea0f-545f-4d06-a6df-6a9e2fca0899','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','316','[类]com.healthboot.controller.AddressController[方法]findPage'),('3f3fb829-ba9f-41b3-a14c-d550d03a3970','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','201','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('3f462766-54f5-4615-9bc9-370f69cece3b','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ai/governance/log/list','18','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('3ffff7de-5c06-4b96-956e-285efc4ce13d','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','141','[类]com.healthboot.controller.CheckitemController[方法]add'),('40146b86-22da-491e-b2b0-11562240460e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','348','[类]com.healthboot.controller.AddressController[方法]findPage'),('402520de-048f-4b18-bbc6-5d7bf4ebc074','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','6','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('406c9f28-b1c0-43c3-9f77-dc353078a52c','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','335','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('407bf642-a147-4239-82d3-0d310529009a','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','205','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('40c4d209-6f6d-4ffd-b5b1-f575e0d92c78','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','405','[类]com.healthboot.controller.AddressController[方法]findPage'),('4116d926-7b44-4659-a705-0e7d530136c6','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','443','[类]com.healthboot.controller.AddressController[方法]findPage'),('41452c3a-1524-48a5-bc70-e31527ab70f4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','388','[类]com.healthboot.controller.AddressController[方法]findPage'),('41eb5469-343b-464d-adb6-106905acfc90','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','396624','[类]com.healthboot.controller.AddressController[方法]findAll'),('41ee2bdc-4a46-4a41-8b4c-5b43c19008cd','admin','pighome','2026-03-15',NULL,'127.0.0.1','/consult/manager/sessions','8','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('424d6f0c-2e8a-4895-a608-bcbef4cde596','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','327','[类]com.healthboot.controller.AddressController[方法]findAll'),('42f0aa4e-e1c7-4506-be45-4582a452f85d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','149','[类]com.healthboot.controller.AddressController[方法]findPage'),('42f3785b-19cc-4b15-8580-43edaff452f7','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','20','[类]com.healthboot.controller.UserController[方法]findPage'),('42fdeed2-e1db-4ef8-a096-cd89040d5296','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/sensitive/list','35','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('43779ac8-ab16-48d2-a680-9a9637384716','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','15','[类]com.healthboot.controller.UserController[方法]getUsername'),('438f48b1-f0cd-4449-bd33-50b1e190de2b','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','122','[类]com.healthboot.controller.CheckitemController[方法]add'),('43e2b683-0c1d-447d-817e-94032901afde','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','149','[类]com.healthboot.controller.MemberController[方法]findPage'),('44d172ee-726b-42ca-81ed-170896c50df0','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','229','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('44f6d665-7aad-419f-9b7b-6c36ac06d767','admin','pighome','2026-03-16',NULL,'127.0.0.1','/order/findLookedPage','133','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('45c76f4b-3264-4919-b5e2-152bac78b9af','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberReport','32','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('460bcb90-5bd2-49ab-99b7-9dd48be0f96f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/sensitive/list','45','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('4613f82f-5b54-4dd4-a2db-022fd9ab0645','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','579','[类]com.healthboot.controller.AddressController[方法]findPage'),('4620baad-8153-46fa-b887-c8f7d14ae393','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','381','[类]com.healthboot.controller.FoodController[方法]findPage'),('465504df-deef-497d-95f3-386bf831de05','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','249','[类]com.healthboot.controller.AddressController[方法]findAll'),('465eac45-b0d0-4a9e-82fd-3c0e73a1531c','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','88','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('46a7035d-5f2b-4c01-af0a-65d00b4186db','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','127','[类]com.healthboot.controller.CheckitemController[方法]add'),('46c0fadc-70ea-4f0c-9b20-c0f2b099d9fb','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('4741d68e-120e-4a23-9cd9-272d198edb1d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findIdInMiddleTable','330','[类]com.healthboot.controller.SetmealController[方法]findIdInMiddleTable'),('47aee39c-86c3-4f49-977a-0ab3c086ba86','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/findPage','207','[类]com.healthboot.controller.UserController[方法]findPage'),('47ec6f62-a52c-4ef5-a572-8b28527af97e','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','8','[类]com.healthboot.controller.MemberController[方法]findPage'),('4869d71d-51d9-4e80-b962-4313e547d3bf','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','11','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('48aee6be-f5d8-47ec-8ec2-a4022a69932e','admin','pighome','2026-03-14',NULL,'127.0.0.1','/setmeal/findPage','11','[类]com.healthboot.controller.SetmealController[方法]findPage'),('48ef5e57-84a3-4ec1-9305-d1febb93b7e5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/scheme/findPage','10','[类]com.healthboot.controller.SchemeController[方法]findPage'),('495ba5c0-ade5-41ab-9f98-4b24b97df640','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','358','[类]com.healthboot.controller.AddressController[方法]findPage'),('49ff32f2-b4a8-4879-9554-fd7a7a00c485','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','109','[类]com.healthboot.controller.MemberController[方法]findPage'),('4a078564-d902-41c5-85c9-8c0b400f81cc','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','225','[类]com.healthboot.controller.MemberController[方法]findPage'),('4a32e0cb-69ba-4d7f-a70b-f644e45cd199','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','314','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('4a6b7b49-ab7b-4cff-bed0-790f2c7977dc','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersettingupload','66','[类]com.healthboot.controller.OrderSettingController[方法]upload'),('4a79acbf-6138-4d7f-a5e9-e58a850bfc26','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmealupload','303','[类]com.healthboot.controller.SetmealController[方法]upload'),('4a9e4a2e-59ea-43a8-a1c5-b851058034ff','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','157','[类]com.healthboot.controller.MemberController[方法]findPage'),('4aa0f21a-fcfa-401f-af6d-246025ff0799','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','1141','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('4aea9f92-a8f0-4b90-91c0-8481b822e0e0','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersettingupload','10849','[类]com.healthboot.controller.OrderSettingController[方法]upload'),('4bdeca12-7397-4e79-abec-a42299fd0ba8','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','147','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('4be391ed-707d-4e30-bab0-2271f9c7e966','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/metrics','22','[类]com.healthboot.controller.ReportController[方法]healthReportMetrics'),('4ca9a268-93d3-48ed-bb14-d836dd76ad70','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/sensitive/list','55','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('4cb00a23-d370-4a3a-b623-d2486c84aa51','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/log/list','21','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('4cdb6e8c-5cf0-4d52-a908-3c18f43eb18b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','333','[类]com.healthboot.controller.SportController[方法]findPage'),('4cf4a4d5-92e5-4119-b27d-386d03c11149','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','239','[类]com.healthboot.controller.MemberController[方法]findPage'),('4d26f0df-7323-4f49-96d2-179c66914f03','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/delete','292','[类]com.healthboot.controller.AddressController[方法]delete'),('4d62ab4b-beac-4192-9542-c390924cf7fe','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findPage','564','[类]com.healthboot.controller.RoleController[方法]findPage'),('4d6f8626-a380-4cb1-87ae-43ffe9065796','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberReport','29','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('4d8a6a99-3d93-4b5b-a669-51bb88426f66','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','340','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('4dc47469-d289-4172-8a26-e58dcb67e52a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','715','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('4e3ad5d1-cab4-4f37-9867-9a39b6d26afe','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getPerosnCount','16','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('4e529f6e-f36a-438e-adb6-68173ac65078','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/add','425','[类]com.healthboot.controller.AddressController[方法]add'),('4e627457-ca9e-41ea-bfca-d82931eea90c','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','1759','[类]com.healthboot.controller.RoleController[方法]findPage'),('4ef500c2-479a-4197-be3a-bf8be555e44c','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitem/delete.do','131','[类]com.healthboot.controller.CheckitemController[方法]deltetByid'),('4f541820-517a-449c-96f2-776b11e8753d','admin','pighome','2026-03-15',NULL,'127.0.0.1','/consult/manager/sessions','22','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('4fddb7c1-00ba-4eaf-bbf3-58dbd76288fb','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','165','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('4ff48ae9-3219-4b00-979a-0fa369697cdd','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','138','[类]com.healthboot.controller.CheckitemController[方法]add'),('500256a6-8d95-4cec-ac48-58274ad6ba51','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','112','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('502295c7-142e-4247-9bc1-bd74fd56fde8','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/address/findPage','369','[类]com.healthboot.controller.AddressController[方法]findPage'),('5036db0f-22b9-4b8c-b46a-27f88dd5fd0f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','296','[类]com.healthboot.controller.AddressController[方法]findAll'),('5044d4d1-e105-42b5-8d26-0d83e776d3ee','admin','pighome','2026-03-14',NULL,'127.0.0.1','/permission/findPage','43','[类]com.healthboot.controller.PermissionController[方法]findPage'),('504b70bb-d4bf-4902-91a4-5e57cec2e35e','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','10','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('516d5ad5-873d-48d8-909c-217cf35eeb35','admin','pighome','2026-03-15',NULL,'127.0.0.1','/spuLog/findAll','16','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('519c1673-de17-4947-b6a1-caf0394a2c48','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','5','[类]com.healthboot.controller.UserController[方法]getUsername'),('51a03b36-0d78-45fb-ae78-3086d2f681a9','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','340','[类]com.healthboot.controller.AddressController[方法]findPage'),('51cc88fe-79c8-45b5-a93e-3e3f86d69998','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','195','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('51dff98a-ebc9-4f8e-9c72-da9954cd6141','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','353','[类]com.healthboot.controller.AddressController[方法]findPage'),('51fc9ff7-59f9-454f-8065-1f7efa0d889f','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/managerWorkload','20','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('52bd4602-fda6-4378-b269-3ca9a54fecb3','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','45','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('52e31e73-af2e-4b92-bc76-05161154c9c4','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/order/cancelReasonStats','13','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('52e72204-a755-49ac-9fae-d449f6386cd6','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','8','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('532cc230-8cff-4217-bd1e-28776e47011b','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findMenuIdByrid','395','[类]com.healthboot.controller.RoleController[方法]findMenuIdByrid'),('536c598f-31b3-4fe5-a519-b1592f9bb111','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','79','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('537bc372-bc2c-4d51-a970-14ad5850bfaf','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findAll','6','[类]com.healthboot.controller.AddressController[方法]findAll'),('538e4689-a19e-4078-bd2d-fefe5d60fe2d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/intervention_control/findPage','123','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('5395ebc6-7f1a-440d-a8d0-4b4516cdaef9','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','1014','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('539b8732-7059-4271-9901-f2a2bee31f86','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/permission/findPage','373','[类]com.healthboot.controller.PermissionController[方法]findPage'),('5447a5a4-df39-4c24-b837-2d0d3b6e0fab','admin','pighome','2026-03-16',NULL,'127.0.0.1','/advice/audit/list','30','[类]com.healthboot.controller.AdviceController[方法]auditList'),('545cf9ea-30ba-40b9-84bd-257261a256c9','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','130','[类]com.healthboot.controller.CheckitemController[方法]add'),('546574ee-dd26-4c1a-b89e-b7c029fea901','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/findRoleIdByUid','126','[类]com.healthboot.controller.UserController[方法]findRoleIdByUid'),('546d1fef-b71d-43f0-886f-67e73f06c9ef','admin','pighome','2026-03-15',NULL,'127.0.0.1','/notification/template/list','5','[类]com.healthboot.controller.NotificationController[方法]templateList'),('547febda-821a-4ccc-8637-919e298d620e','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getPerosnCount','8','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('5489f5fd-aaec-4065-bd69-e2e3de9b7920','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/edit.do','344','[类]com.healthboot.controller.CheckGroupController[方法]edit'),('54cdc8e8-99b6-4187-a20f-3b8fb2d14730','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findPage','174','[类]com.healthboot.controller.AddressController[方法]findPage'),('54d45c01-4db5-44bf-9911-d14398bd7ebc','admin','pighome','2026-03-15',NULL,'127.0.0.1','/scheme/findPage','16','[类]com.healthboot.controller.SchemeController[方法]findPage'),('55016ecd-3b23-44b3-982a-9939c576496e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','183','[类]com.healthboot.controller.SetmealController[方法]findPage'),('55061511-b548-49c2-95ac-a9ebd0272cea','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','130','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('5515dc62-bac5-4be2-8639-67cf10ee6630','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','292','[类]com.healthboot.controller.AddressController[方法]findPage'),('551753f9-9696-4cef-8b49-fe6c4b77d23f','admin','pighome','2026-03-15',NULL,'127.0.0.1','/checkitemfindPage','17','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('5578dc6b-a468-41d9-93f3-cba07a06e397','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','398220','[类]com.healthboot.controller.AddressController[方法]findAll'),('55885292-a620-4984-9369-cb42188f9aff','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','390','[类]com.healthboot.controller.AddressController[方法]findPage'),('55d5da8d-5905-4844-b08a-b4343cb5e413','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findAll','17','[类]com.healthboot.controller.AddressController[方法]findAll'),('55db6a87-9916-4b32-939d-e795d8141a0e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','736','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('55f08834-9d9d-4924-98a7-9b1da86e2e23','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','117','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('560fa28a-d31d-4316-a67d-ea314d4b5d78','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','130','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('56314b8a-02d3-4817-a508-6f8ec20a6987','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/edit.do','127','[类]com.healthboot.controller.CheckitemController[方法]edit'),('57170312-c0b5-4b13-a7dc-84e74dd11ee6','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','14','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('577d49f9-ec11-4373-a325-51690c512a20','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','965','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('57a35207-5463-47cc-bccf-bd6c17bbef7b','admin','pighome','2026-03-14',NULL,'127.0.0.1','/role/findPage','10','[类]com.healthboot.controller.RoleController[方法]findPage'),('58aa2fa0-4ec0-4d53-8c60-879e149b64dd','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('594b48a2-ba84-49e2-a931-89951b42cdd3','admin','pighome','2026-03-15',NULL,'127.0.0.1','/advice/audit/list','8','[类]com.healthboot.controller.AdviceController[方法]auditList'),('594ce0a1-9cf5-440f-b3f0-f66a2c41fb78','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','3474','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('5991a6c1-c48d-46ab-b52c-11214ab26105','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','116','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('59b0e461-785a-4815-b594-0871bcebf827','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','90','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('5a4086ec-5192-403d-bb9d-b8a3ed87db71','admin','pighome','2026-03-15',NULL,'127.0.0.1','/user/getUsername','248','[类]com.healthboot.controller.UserController[方法]getUsername'),('5a5d2cd4-b702-4dd8-8e50-b48dd39434f9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','694','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('5aa0ffa7-bd5e-4b12-957b-64aba9c1e0b7','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','842','[类]com.healthboot.controller.UserController[方法]getUsername'),('5ad07788-f601-4fbc-8253-0c47293114e2','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/findPage','147','[类]com.healthboot.controller.UserController[方法]findPage'),('5ae86b94-a0c4-4ffc-8494-f4629a13d9dd','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/log/list','50','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('5b04b1f8-7400-4053-b16d-c120834ba525','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/managerWorkload','19','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('5b3bcbe0-1ff7-4719-8df1-b4c285eb32dd','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','268','[类]com.healthboot.controller.MemberController[方法]findPage'),('5b77f958-e836-4b96-b6d7-190bb872349f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','1097','[类]com.healthboot.controller.AddressController[方法]findPage'),('5bd639b6-4149-4ada-aac7-ddaa99a9e2e2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','15','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('5bf75844-e761-4e6f-827e-594bc448e861','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','170','[类]com.healthboot.controller.SetmealController[方法]findPage'),('5bfab709-f978-4bf3-b032-a91908010b61','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','198','[类]com.healthboot.controller.SetmealController[方法]findPage'),('5c07b744-8649-455b-bdd1-c1ff5a5a21bd','admin','pighome','2026-03-14',NULL,'127.0.0.1','/menu/findPage','28','[类]com.healthboot.controller.MenuController[方法]findPage'),('5c0f4d80-bfea-4f38-92d5-26be4e061d2a','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','93','[类]com.healthboot.controller.SetmealController[方法]findPage'),('5c327cc3-d780-4b43-aee3-7160095a05b8','admin','pighome','2026-03-16',NULL,'127.0.0.1','/advice/audit/list','30','[类]com.healthboot.controller.AdviceController[方法]auditList'),('5c3aa667-a690-484c-991d-c0e91d7812d8','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','1643','[类]com.healthboot.controller.SetmealController[方法]findPage'),('5ca03297-3219-4e17-8b67-a241c15823f5','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','242','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('5d37147a-fdc3-4754-93e6-c2e860bd6902','admin','pighome','2026-03-16',NULL,'127.0.0.1','/scheme/findPage','46','[类]com.healthboot.controller.SchemeController[方法]findPage'),('5d8b5a1d-8b6f-422d-9ed3-6cfd885a4b26','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','22','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('5d9e86bb-5329-4167-aef2-c74d59dbff68','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('5dc63412-9e9e-48f6-8e56-35d973c40401','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmealupload','1814','[类]com.healthboot.controller.SetmealController[方法]upload'),('5e0c8753-c4c6-4c27-a672-c1ce3e630a4c','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','460','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('5e0e6b4d-ca93-4584-95e5-2cbbf7fe0acf','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','151','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('5e16c0b4-66cf-41fa-a484-8c5a2173e11a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','571','[类]com.healthboot.controller.UserController[方法]getUsername'),('5f221125-5719-48e9-9351-4aaa473502e7','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','367','[类]com.healthboot.controller.FoodController[方法]findPage'),('5f284617-26e0-40ee-bb2d-672f3f34aacd','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getPerosnCount','16','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('5f601876-6500-4895-9d4a-22d0a51f44d4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','140','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('5f63c061-975e-4603-ad98-e3689895a2e2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findPage','539','[类]com.healthboot.controller.AddressController[方法]findPage'),('5f6a108a-6595-4bdf-a9d2-322c45c1cd50','admin','pighome','2026-03-15',NULL,'127.0.0.1','/spuLog/findAll','7','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('5f934931-db5b-4802-912c-ae67c2ad836e','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','189','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('5fbd4c78-de14-4eb7-a19a-f8a822d93300','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','80','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('60328000-3a1a-4187-8dd2-66346a5e5d32','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','7','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('60889129-b17f-4b36-8cc1-78d82372bfa4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','161','[类]com.healthboot.controller.MemberController[方法]findPage'),('61400277-d942-4212-8b38-04c72fc972a5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','664','[类]com.healthboot.controller.UserController[方法]getUsername'),('61d5b443-083a-422f-ada6-6b61d04efa0c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/sensitive/list','26','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('622f781f-f699-499d-be19-945ff97ebc61','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','148','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('62a3e2e8-2b4d-4511-9859-81d6d5810a04','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','248','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('62b96747-0e4b-497d-8f86-048d753d0c6b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','931','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('62fccc4a-310a-4719-bbb0-905792d3deeb','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','178','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('6339cda7-6a15-46d0-a915-48d5e9f67e34','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397305','[类]com.healthboot.controller.AddressController[方法]findAll'),('633aa0d6-fd8a-4b3e-83db-7e276cfe01f2','admin','pighome','2026-03-15',NULL,'127.0.0.1','/member/findPage','49','[类]com.healthboot.controller.MemberController[方法]findPage'),('633d097a-ff0c-4e4e-bc90-3607787ccbf6','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','163','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('635679f5-7796-4a07-b56f-6bcbfc3aea58','admin','pighome','2026-03-16',NULL,'127.0.0.1','/food/findPage','21','[类]com.healthboot.controller.FoodController[方法]findPage'),('63a88ece-9d81-4361-93b5-8052fae6786f','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','726','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('63b873c9-435e-4ae6-8a2b-5173a3a612e2','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','144','[类]com.healthboot.controller.MemberController[方法]findPage'),('63e362b1-34a5-4919-9546-47bb68adcb00','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/log/list','37','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('64a9afd5-959b-4066-a591-09eaf5b4be94','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397695','[类]com.healthboot.controller.AddressController[方法]findAll'),('6547d734-4427-48e4-be83-a3933efe3998','admin','pighome','2026-03-15',NULL,'127.0.0.1','/advice/audit/list','16','[类]com.healthboot.controller.AdviceController[方法]auditList'),('657375cc-d276-4a6b-8812-d3e3afe015cd','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('66425158-e4f6-4cd0-8af0-f6fbab27363a','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/menu/findPage','1158','[类]com.healthboot.controller.MenuController[方法]findPage'),('664ac1e3-55e4-4b9a-8372-5894797a28b1','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','370','[类]com.healthboot.controller.AddressController[方法]findPage'),('66958361-5477-432b-b489-1dc470e0a0a4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberReport','13','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('67866677-a6f6-4d36-9149-d5223c4537f6','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','117','[类]com.healthboot.controller.MemberController[方法]findPage'),('680d48fa-2e13-44a1-aca5-3ed4a5cb9d8f','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/department/all','4','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('682b715d-78a0-438c-8c03-5cccd0032650','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','4562','[类]com.healthboot.controller.AddressController[方法]findPage'),('68920b42-2281-47c0-9441-9955aedbb7b5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','899','[类]com.healthboot.controller.AddressController[方法]findPage'),('68e2fca6-5d9b-4f5e-b6e7-9ec1977bcf95','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberAgeReport','180','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('69399742-6470-4cf6-8195-6a125ecc61d0','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','370','[类]com.healthboot.controller.RoleController[方法]findPage'),('695c6676-992b-42af-904b-f04343687b12','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','165','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('6a1da918-58f3-4927-abe9-fac8339052cf','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','430','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('6a3b4666-5334-4653-9174-2316642bcbfd','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkitemfindPage','36','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('6a545370-b91b-49f0-95d5-458935b2d8c2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','1439','[类]com.healthboot.controller.SetmealController[方法]findPage'),('6a8309e4-808b-42e4-aebe-fc179153dca1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkitemfindPage','40','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('6ad204f2-2e6a-4cd8-9e61-fa7d8f594eaf','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','413','[类]com.healthboot.controller.SportController[方法]findPage'),('6b389cdc-3735-4d69-a442-0de159dad307','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/audit/list','7','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('6b3bdc2e-e114-4eaf-bc16-6aba63f52656','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','155','[类]com.healthboot.controller.MemberController[方法]findPage'),('6b3df0a8-6d9a-4677-a84d-7979d60bfadd','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','181','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('6b571936-df41-40e4-b82c-e4d96777d323','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','117','[类]com.healthboot.controller.CheckitemController[方法]add'),('6b6758a5-052e-47d5-946d-eddd3871b666','admin','pighome','2026-03-16',NULL,'127.0.0.1','/advice/audit/list','32','[类]com.healthboot.controller.AdviceController[方法]auditList'),('6ba824da-8c73-423f-bff9-512ecaafd2d1','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','25','[类]com.healthboot.controller.UserController[方法]findPage'),('6bd03d68-2238-4970-8c06-43e5c8db7302','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','107','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('6bdc761e-dc3d-464a-ad95-b23243675c92','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','483','[类]com.healthboot.controller.RoleController[方法]findPage'),('6c00fad5-a25a-443d-9f7a-635ad49c6c91','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmealupload','652','[类]com.healthboot.controller.SetmealController[方法]upload'),('6d3be36b-5bdf-41c0-a69c-68752cb4cc22','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','24','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('6d70ac4f-dd2a-4d06-a097-2ebdb96ee5bb','admin','pighome','2026-03-14',NULL,'127.0.0.1','/report/health/audit/list','29','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('6d92e1f0-9c93-4dab-ab08-a9bc17054846','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','19','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('6de54307-8b70-4a3f-bbfc-f7c34b824fe2','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','137','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('6e2d8deb-2156-4855-a742-738bf629c26a','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/audit/list','5','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('6e5bc017-8aa6-4192-850f-d525c8e31bb4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','24','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('6e667339-9d32-44d1-a9ef-d47288db4416','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','6','[类]com.healthboot.controller.UserController[方法]getUsername'),('6ecd451a-3ff6-4669-b98d-9bc67c0deb49','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','735','[类]com.healthboot.controller.UserController[方法]getUsername'),('6f4dbbe2-dcec-46d0-aeb9-93b0603fc860','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','597','[类]com.healthboot.controller.UserController[方法]getUsername'),('6fb07593-e634-4d66-b85b-65fb7f85271a','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findAll','395','[类]com.healthboot.controller.AddressController[方法]findAll'),('6fb17f34-774f-4498-8b35-12133c022d71','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','317','[类]com.healthboot.controller.UserController[方法]getUsername'),('700057b5-88ef-4dd0-a1ee-1d423ecdb9e0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','4','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('7002331d-2008-4c25-a571-2a3a045e73c5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','195','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('702cf53e-13fb-4873-9e07-4d27d66c9f0e','admin','pighome','2026-03-15',NULL,'127.0.0.1','/setting/list','5','[类]com.healthboot.controller.SystemSettingController[方法]list'),('705d9ff2-3816-49f2-9b0a-95ef52f5b9da','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','644','[类]com.healthboot.controller.AddressController[方法]findPage'),('70638f37-0c1c-441f-a9f0-2894b1b0365c','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','160','[类]com.healthboot.controller.SetmealController[方法]findPage'),('70a6e30d-734c-49ce-8d78-d23e5dc4135f','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','337','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('70d0bf57-25a8-4f9d-aaca-c6ed058f1b3d','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberAgeReport','173','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('7128c097-e882-4744-a829-aac09ab74a77','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','25','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('723c2c06-a43b-4410-b8d7-efbb1973fa92','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','542','[类]com.healthboot.controller.SportController[方法]findPage'),('7244957a-e7f0-4437-a573-4ea666482111','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','128','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('725b7cdf-9a92-4f1f-98b5-77a71dd511e5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','32','[类]com.healthboot.controller.AddressController[方法]findPage'),('730a8604-3375-463a-9f94-778b48699718','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/exportExcel','78','[类]com.healthboot.controller.MemberController[方法]exportBusinessReport'),('73101e3a-02b6-442b-b6f6-1cfed51e0f71','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','631','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('73169051-9778-445d-80b4-3026561e79c4','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','226','[类]com.healthboot.controller.SetmealController[方法]findPage'),('731dff5e-2fb6-4628-abad-76459f9af52a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','1752','[类]com.healthboot.controller.AddressController[方法]findPage'),('7434df83-a004-4e06-9911-95b15d8df12e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','232','[类]com.healthboot.controller.MemberController[方法]findPage'),('743ffeb9-fa33-4f36-8f67-fa192b2502f3','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findPage','147','[类]com.healthboot.controller.UserController[方法]findPage'),('74523a1d-10bf-459b-ba77-6c87c8d75c8a','admin','pighome','2026-03-15',NULL,'127.0.0.1','/checkitemfindPage','11','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('74df29b2-3ec7-4315-9ffd-8320e8f63910','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/delete.do','573','[类]com.healthboot.controller.CheckGroupController[方法]delete'),('74e09f0c-a7e8-41d5-82f1-d0e67fcedbfb','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','142','[类]com.healthboot.controller.MemberController[方法]findPage'),('75492db3-3f81-4ff5-b2ed-2afce341430c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/food/findPage','9','[类]com.healthboot.controller.FoodController[方法]findPage'),('75540565-af2f-46b0-8189-1a39a93cf5a6','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','7','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('758ba20b-248a-481f-ad9c-6eb1099e53cb','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','323','[类]com.healthboot.controller.FoodController[方法]findPage'),('75f0941f-b650-472d-bc72-17cbf75e46e0','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','24','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('75f78471-2c18-409d-b119-1d18b475c704','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findPage','32','[类]com.healthboot.controller.AddressController[方法]findPage'),('75fe2ffd-536f-4d5d-bba7-3c054a8ed755','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','117','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('761fe88a-05d3-4621-9915-17d734bd4002','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','19','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('762dfbb1-c8fe-4ef9-8676-2bd9933c7d15','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','211','[类]com.healthboot.controller.UserController[方法]getUsername'),('766634f6-7cff-4dab-b4ec-125c9a5c033b','admin','pighome','2026-03-16',NULL,'127.0.0.1','/intervention_control/findPage','27','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('76a8760b-c9b2-4fca-afda-044dff19c5d4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','824','[类]com.healthboot.controller.AddressController[方法]findPage'),('76bdc655-e05b-4a6f-ae3a-b6304cdb97e2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersettingupload','4708','[类]com.healthboot.controller.OrderSettingController[方法]upload'),('76fe982b-c8ad-47ac-925a-52862fbb5abe','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/metrics','32','[类]com.healthboot.controller.ReportController[方法]healthReportMetrics'),('779a8800-6926-4ce4-a1df-de25d494452b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','367','[类]com.healthboot.controller.FoodController[方法]findPage'),('77a656f6-b20a-4e0e-99da-c76ff2a06f50','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/cancelReasonStats','33','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('78315af9-5f40-486f-88d0-d21f9ab2ba36','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','217','[类]com.healthboot.controller.MemberController[方法]findPage'),('7846daba-1eec-4ef7-ac9d-e652ac34759a','admin','pighome','2026-03-15',NULL,'127.0.0.1','/intervention_control/findPage','63','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('78557087-008c-48d8-a871-4ee16b7d1f80','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','373','[类]com.healthboot.controller.UserController[方法]getUsername'),('785973e3-9316-4362-8955-92653d6d9717','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/edit.do','1374','[类]com.healthboot.controller.CheckGroupController[方法]edit'),('785a7d79-fe77-4f93-8e7c-e9aaa13deb22','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','6','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('789611b9-7d17-4cd4-8cbe-16ac4e76475a','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','106','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('78e7a75c-a551-49bf-a9c7-5995d757ef19','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','81','[类]com.healthboot.controller.SetmealController[方法]findPage'),('795c2aa9-c1a2-477a-ae08-a74bddb2e726','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findIdInMiddleTable','69','[类]com.healthboot.controller.SetmealController[方法]findIdInMiddleTable'),('7973fa69-d7d3-4ddf-b900-203cb551ac02','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','352','[类]com.healthboot.controller.AddressController[方法]findPage'),('7984a691-8363-4753-8d9d-139018565b33','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','144','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('79d0c58a-5b29-4295-a7af-60f19d472784','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','854','[类]com.healthboot.controller.UserController[方法]getUsername'),('7a810457-c9a8-4cc3-b149-3853f160dda8','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('7ab1ddb3-8fd2-4fdb-9145-373b151cb5d8','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('7ac3a3ee-cb7c-4e75-a643-48c6adc6c64b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('7ad169b6-7fc5-4986-9501-885afcdf5520','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findAll','21','[类]com.healthboot.controller.AddressController[方法]findAll'),('7bec6fb8-6e57-460c-9592-32199f806654','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','77','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('7c043d3f-f75a-4d10-acfb-75a1d24b8955','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','2308','[类]com.healthboot.controller.AddressController[方法]findPage'),('7c54e49c-7127-4465-81da-3a227234b522','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','835','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('7c635c1e-e58c-4e2b-9788-e8730f36219a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkitemfindPage','21','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('7c965939-6bd9-4930-82d5-6989134bc15a','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','51','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('7cdb729c-42dd-43dd-82db-f3d184cba8b9','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','163','[类]com.healthboot.controller.MemberController[方法]findPage'),('7cf3f84e-eecf-4be1-8458-7879333fdc7b','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/user/findPage','77','[类]com.healthboot.controller.UserController[方法]findPage'),('7d110bc8-0f4f-46cc-b5a5-14a79e553f1e','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','399','[类]com.healthboot.controller.UserController[方法]quit'),('7d331ac9-f711-47b8-a1c0-4e4c6ddcdd5c','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','12','[类]com.healthboot.controller.UserController[方法]findPage'),('7d415575-4ea4-4b14-9291-fef59155e8c1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','24','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('7d481472-88b5-484a-ab67-9ca7600e6475','admin','pighome','2026-03-15',NULL,'127.0.0.1','/checkgroup/findPage','16','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('7d71a07f-4e6e-477b-8d1e-e42ae6233a61','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','92','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('7db61b52-11ae-4da8-9bff-610340957096','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','231','[类]com.healthboot.controller.MemberController[方法]findPage'),('7deef104-bd78-4c42-88b8-f980cfd30d62','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','43','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('7e133d01-4dbb-4801-8def-8a9c6c204db1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/scheme/findPage','44','[类]com.healthboot.controller.SchemeController[方法]findPage'),('7e8f439e-a77a-49de-b852-0b2dd0689edb','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','10','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('7ec86b09-10d2-4de8-bb1c-29acc55254e0','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/add','1551','[类]com.healthboot.controller.SetmealController[方法]add'),('7f09fcda-dc79-459f-a410-b478285ec9a1','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','17','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('7f4c998f-61db-4fdc-b10a-ec7ab0cfb5aa','admin','pighome','2026-03-16',NULL,'127.0.0.1','/systemSetting/list','31','[类]com.healthboot.controller.SystemSettingController[方法]list'),('7f9298ff-3f15-42b1-b023-28c58ccf41e6','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','131','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('7ff7763e-b45f-49bc-90ed-e3f006760e28','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','911','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('7ffb400e-6598-4f62-8589-e21e28841416','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','356','[类]com.healthboot.controller.AddressController[方法]findPage'),('80105bb2-733e-44a4-b8ef-027be6cabc83','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','2336','[类]com.healthboot.controller.RoleController[方法]findPage'),('8084caf2-a828-468b-a2af-5d0f3ca77a08','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','410','[类]com.healthboot.controller.UserController[方法]quit'),('80dc001c-0629-44b5-8086-81b9f7b37203','admin','pighome','2026-03-15',NULL,'127.0.0.1','/food/findPage','18','[类]com.healthboot.controller.FoodController[方法]findPage'),('81d195f8-49e2-4c43-859f-a5c25dce849f','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitem/findAll.do','209','[类]com.healthboot.controller.CheckitemController[方法]findAll'),('8244f170-8e79-4ca3-a92a-075640ed60e7','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','2','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('8248e9e4-451f-4e94-b4e8-1aac8872880a','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','372','[类]com.healthboot.controller.RoleController[方法]findPage'),('82f1177d-e389-4a3d-b552-d300745d81bb','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberAgeReport','13','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('83451c9d-e8d3-4f18-9b20-910209aa5ec3','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','11','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('83507c5e-5765-4209-947d-0f7a5fd37503','admin','pighome','2026-03-15',NULL,'127.0.0.1','/sport/findPage','7','[类]com.healthboot.controller.SportController[方法]findPage'),('83ae4c2b-f427-4440-85cc-bfc6df44f1a1','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397829','[类]com.healthboot.controller.AddressController[方法]findAll'),('83e4bee5-e0f5-4183-aac0-045c68e7bd5c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberAgeReport','33','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('8400e1e4-682c-40f2-9dc0-00c8ee9abaf3','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','216','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('84958245-53b5-4ff3-b2c9-1b6f39728282','admin','pighome','2026-03-14',NULL,'127.0.0.1','/setmeal/findPage','8','[类]com.healthboot.controller.SetmealController[方法]findPage'),('84a38a04-07f3-4a32-9d8f-6521c83746ff','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','116','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('84a7adb0-7c6e-4557-ad14-216958822fae','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','69','[类]com.healthboot.controller.SetmealController[方法]findPage'),('850cd76e-48de-4172-ba78-7c2fd2026078','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','69','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('8522d1da-d479-41f5-8d80-bac4e2cc611e','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('8533ed87-9f02-4ceb-98d8-151d7f23488f','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','239','[类]com.healthboot.controller.SetmealController[方法]findPage'),('857656a5-49b3-48cb-904b-fa94b0cad63c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findAllSetmeal','345','[类]com.healthboot.controller.SetmealController[方法]findAllSetmeal'),('85790cbb-0c53-431e-9301-498fb8596775','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/permission/findPage','652','[类]com.healthboot.controller.PermissionController[方法]findPage'),('85912ba1-51ef-400f-9728-6a6181d36b10','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','0','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('85a31b6e-8934-4326-8507-3874ecc5190d','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','577','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('85a599df-b9f0-4d14-836f-7e1767813057','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','367','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('85bdb2ac-8a40-4530-b812-f2d7878dfbf4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','161','[类]com.healthboot.controller.MemberController[方法]findPage'),('85c05ca3-f46a-4564-9324-4506484d6892','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','178','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('863f4e65-6e49-4cc0-9845-6d358e8f3603','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getSetmealReport','562','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('8655293f-e669-4380-b7e0-d4b0e2eb52a3','admin','pighome','2026-03-14',NULL,'127.0.0.1','/menu/findPage','28','[类]com.healthboot.controller.MenuController[方法]findPage'),('86823da5-4cbd-4959-bb6e-5eb6f5046001','admin','pighome','2026-03-16',NULL,'127.0.0.1','/intervention_control/findPage','38','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('86ac8d85-2b45-43bd-b706-d642a85f813b','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','50','[类]com.healthboot.controller.MemberController[方法]findPage'),('86afc8fb-288d-46e0-985e-34de89cc5598','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','269','[类]com.healthboot.controller.AddressController[方法]findAll'),('86e48ef3-e8bc-4c4b-8f5c-f1674d56514d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/prompt/list','29','[类]com.healthboot.controller.AiGovernanceController[方法]promptList'),('86f22d7f-7d2a-4fd3-88ad-a4c586a44423','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/add','340','[类]com.healthboot.controller.AddressController[方法]add'),('8706c897-3786-4843-b0d0-a7c9cc193c54','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersettingupload','1682','[类]com.healthboot.controller.OrderSettingController[方法]upload'),('871d2684-fab8-40e6-a58f-1f6cfa3976d9','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('87361918-6c8a-4988-8241-4cfd0931581d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','30','[类]com.healthboot.controller.MemberController[方法]findPage'),('87cb9068-71f9-48c0-9362-6999d7fee490','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findAll','21','[类]com.healthboot.controller.AddressController[方法]findAll'),('87f2f95c-147b-42b1-b905-8fe9db15db81','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','892','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('8838741d-cda5-4e37-a06a-6daf90f44e39','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','657','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('88d384d9-cf87-445d-9eff-1aeed86ba3b5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','396873','[类]com.healthboot.controller.AddressController[方法]findAll'),('88fa51b4-0a81-4178-a6b1-71ea9e97d44d','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','324','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('8976165c-220d-43fa-af73-4d7036bb3d61','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkitemfindPage','23','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('89886cc3-18d0-4701-b4b7-77baf7d95bf3','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','160','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('89c94b80-677b-4167-a7a2-faa201adf714','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/sensitive/list','22','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('89de5114-8a06-4c49-9856-14d92926b8d1','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','1449','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('89f6f430-47c7-4f97-a285-be53d9c7a4b5','admin','pighome','2026-03-15',NULL,'127.0.0.1','/checkgroup/findPage','7','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('8a432ced-3f07-4d88-b7d9-c563520ac577','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','118','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('8a72c790-a16e-4fcc-931b-080bb7e53506','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','367','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('8aefc8a8-efe5-4597-bbac-64a9b8c55bb2','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','75','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('8b25c556-07cf-4959-aafc-52e53937e18d','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/cancelReasonStats','27','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('8bbcc319-5285-4594-9379-83e9f2ec53e0','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','305','[类]com.healthboot.controller.AddressController[方法]findPage'),('8be3f438-0ba0-490f-a6f3-d8682b10f152','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkgroup/findPage','26','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('8bf380d7-7b43-4c29-9006-efac9b1252d5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','371','[类]com.healthboot.controller.SportController[方法]findPage'),('8c99a67c-5c44-4cb9-ab68-595cceb4703f','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','407','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('8ca11c89-8bd0-4f91-a972-7608fd0e7993','admin','pighome','2026-03-16',NULL,'127.0.0.1','/followup_task/myList','20','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('8cffa014-6068-48d5-bdc2-a8a4c46eafff','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','59','[类]com.healthboot.controller.UserController[方法]getUsername'),('8d03990f-bd81-4e10-ba43-76e3d1195066','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/upload','627','[类]com.healthboot.controller.AddressController[方法]upload'),('8d06c705-d892-4f05-9a21-165740725003','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','898','[类]com.healthboot.controller.SetmealController[方法]findPage'),('8d22c295-96a6-4294-b37b-452ae5b60d15','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','253','[类]com.healthboot.controller.MemberController[方法]findPage'),('8dedde82-5525-42f1-9f1a-0947da9d7fa6','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/sensitive/list','55','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('8e4f1f19-7920-4e35-abf8-692af734350a','admin','pighome','2026-03-14',NULL,'127.0.0.1','/permission/findPage','21','[类]com.healthboot.controller.PermissionController[方法]findPage'),('8e776575-1cb8-4fda-85f7-ab60b4ba1deb','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','148','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('8e9c966d-3dbd-4428-be6f-e2889caa3718','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','135','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('8ec7ff85-280d-4b95-aa5f-9192adad5d33','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397614','[类]com.healthboot.controller.AddressController[方法]findAll'),('8ed58438-d831-4d5a-b7d5-6f30ed716062','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','127','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('8ef9ea51-ae99-49ad-a543-8fb6b7bb6328','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','94','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('8f1d43c8-d635-4fbe-bf18-c3980139890d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findIdInMiddleTable','651','[类]com.healthboot.controller.SetmealController[方法]findIdInMiddleTable'),('8f8c3d80-316c-42c4-8a1d-78540a53ded4','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('8fd190cb-0b8b-4123-9dbc-ff339eb449f9','admin','pighome','2026-03-16',NULL,'127.0.0.1','/consult/manager/sessions','18','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('90197a63-82dc-413d-9ee4-6dd51ce58dd2','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/food/findPage','239','[类]com.healthboot.controller.FoodController[方法]findPage'),('9074bc82-4898-4963-a4a1-a7fed836498a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/intervention_control/findPage','48','[类]com.healthboot.controller.Intervention_control[方法]findPage'),('9089b006-aa80-4c4d-bde6-4786bc24c75f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/order/findLookedPage','144','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('90c2bb81-6d6b-4787-82b5-e3284fc2d8be','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','261','[类]com.healthboot.controller.MemberController[方法]findPage'),('90e07a6c-ffc5-4552-9765-d165d8aee877','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','120','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('913bd4da-834f-4baf-81e3-2de0b763354e','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('914b2fff-3af4-4688-b878-81151c74dde3','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','1114','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('9188f74a-911e-4007-b54d-491e144e612f','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/edit.do','232','[类]com.healthboot.controller.CheckitemController[方法]edit'),('91da2998-3461-4748-84e5-adac1f679ac9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findAll','511','[类]com.healthboot.controller.AddressController[方法]findAll'),('92123135-2965-4a96-bd86-364572222ad2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/spuLog/findAll','26','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('922b14e1-bf94-47da-85a1-a0290a650a47','admin','pighome','2026-03-14',NULL,'127.0.0.1','/permission/findPage','15','[类]com.healthboot.controller.PermissionController[方法]findPage'),('92839429-2573-4fa8-a3ac-1816786dbf86','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','824','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('9283c783-89fb-427b-a376-0881aecb7cc0','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','900','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('92cffb9b-5f92-489b-8eeb-01fdd49375cd','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersettingupload','4505','[类]com.healthboot.controller.OrderSettingController[方法]upload'),('92d5005d-6788-472b-a4c9-6494340ca0c0','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','154','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('93723bca-269a-4f93-8e71-d4206a4ba960','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','709','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('9389354a-8c8a-4063-bacf-75c15c7f0150','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','1800','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('94cfc14f-c2de-4f08-9341-e9d099bd424e','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','202','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('9549eedd-5c6a-4fb9-93a3-1ae3a3784969','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','297','[类]com.healthboot.controller.AddressController[方法]findAll'),('9569adde-5b53-4f09-9c14-1680810ee4f7','admin','pighome','2026-03-16',NULL,'127.0.0.1','/sport/findPage','19','[类]com.healthboot.controller.SportController[方法]findPage'),('957851f5-157b-4257-88c0-16a8ed8b5f2c','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','70','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('95cef016-13ac-4010-9983-798dd869c88e','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','512','[类]com.healthboot.controller.MemberController[方法]findPage'),('95d135d3-8069-477a-9cb9-5666800316ea','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','114','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('95fb1f29-aa2f-479a-8244-9c483d8b23cd','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('960d21f1-9096-45b3-bb5e-1c53be4aca06','admin','pighome','2026-03-16',NULL,'127.0.0.1','/systemSetting/list','8','[类]com.healthboot.controller.SystemSettingController[方法]list'),('96bc73f1-f5d8-414f-8d63-fb6abfef0b6d','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','56','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('9744d684-55d8-48ce-b6a5-7f271bd68a4e','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/prompt/list','11','[类]com.healthboot.controller.AiGovernanceController[方法]promptList'),('97bf04a0-3933-486a-8e5f-709ba6922f34','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','13','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('987264b6-8027-4c73-82b3-a209ddc6af72','admin','pighome','2026-03-15',NULL,'127.0.0.1','/user/getAllMenus','199','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('9882cf99-97d3-4b44-8ebc-dc66262efe62','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','915','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('98a332f0-cada-4f78-8c9f-336e96b2e1c2','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','9','[类]com.healthboot.controller.UserController[方法]findPage'),('992092b4-70a5-4f14-8b5f-bc906cd4bc51','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/member/findPage','192','[类]com.healthboot.controller.MemberController[方法]findPage'),('9932333c-7010-4760-ac06-60799c08742f','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','120','[类]com.healthboot.controller.MemberController[方法]findPage'),('9970fa65-4ece-46ff-b6ec-f62121548602','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/cancelReasonStats','37','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('99ac8437-0161-44da-b7f5-e38817934d67','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','184','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('9a3185ee-feff-4a84-81c3-b784eeb96f08','admin','pighome','2026-03-14',NULL,'127.0.0.1','/report/getSetmealReport','9','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('9a4c1352-8be7-4f37-8a8c-d27ff603e369','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','740','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('9a5868ce-9751-4e2f-ae0e-4021e44e0b6d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberAgeReport','41','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('9a69e7d7-4d1a-4fc2-b3de-8b5c58245704','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/food/findPage','582','[类]com.healthboot.controller.FoodController[方法]findPage'),('9ab25bff-5ce4-4a5e-8b75-a871ecf1d39d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/metrics','18','[类]com.healthboot.controller.ReportController[方法]healthReportMetrics'),('9af1917c-31bd-48ba-b9d4-3581395136fc','admin','pighome','2026-03-14',NULL,'127.0.0.1','/menu/findPage','29','[类]com.healthboot.controller.MenuController[方法]findPage'),('9b20ecac-acab-4ae4-b7a0-3776c967f44b','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/address/findPage','256','[类]com.healthboot.controller.AddressController[方法]findPage'),('9b8d7aeb-ded4-4c48-a52e-5175920432f1','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/getMemberAgeReport','12','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('9b9b6e77-c245-4650-9c5a-cecc2be76c41','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('9bb5d5eb-7d84-427d-a71b-326ab036489b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','363','[类]com.healthboot.controller.FoodController[方法]findPage'),('9bc36f58-bedd-4c65-bebc-8ad43f4aef16','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','247','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('9be60254-475c-4d06-b8ca-d8b74f9bc482','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('9cbdd1d5-4152-4fd3-8eeb-bf38361663c1','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','21','[类]com.healthboot.controller.UserController[方法]findPage'),('9cd8c744-689c-4279-b2fe-8b61c5bef5b8','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('9cdd48cf-ae98-41c9-909c-ada78e329cd9','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','81','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('9d3cf8fb-9238-4443-8c0d-a3859d9f8c2d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397825','[类]com.healthboot.controller.AddressController[方法]findAll'),('9d771ffb-0e64-4e65-ba38-343f20fa224b','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','907','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('9d881d1b-3335-4da7-bb3d-bb35fa634296','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','145','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('9db0766b-8cce-4fee-919c-a3f82ad60a34','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','214','[类]com.healthboot.controller.MemberController[方法]findPage'),('9e1c3950-4ab2-4868-98ab-bae0fcb131f5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberReport','36','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('9e2967a4-7406-416e-8777-eff6c1908984','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','144','[类]com.healthboot.controller.MemberController[方法]findPage'),('9e2e45d8-8b4e-4dff-91e4-cd495b396d5a','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/audit/list','20','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('9e62b5ff-669e-4b81-8cb2-5a53859af14d','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/getMemberAgeReport','6','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('9eebb524-3340-44ce-9914-47f1b84e132c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','155','[类]com.healthboot.controller.MemberController[方法]findPage'),('9ef645d3-b2f0-49e7-8d7d-95548dd988ca','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','5756','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('9f113924-3d79-4c9f-aac5-5caddd7b72de','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','434','[类]com.healthboot.controller.FoodController[方法]findPage'),('9fba380f-4816-4470-8345-f357c6005eba','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findPage','641','[类]com.healthboot.controller.AddressController[方法]findPage'),('9fd8d5d3-5951-4ae7-8aeb-8d88872b9d4c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','619','[类]com.healthboot.controller.AddressController[方法]findPage'),('a0214723-730c-4e44-9bf9-d7d4f8f126d4','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','274','[类]com.healthboot.controller.MemberController[方法]findPage'),('a04cf94e-8344-4e31-9b06-4ed25b39f879','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','569','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('a0b31239-741c-4baf-8d9e-a779f7513dac','admin','pighome','2026-03-15',NULL,'127.0.0.1','/order/findLookedPage','9','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('a0e17337-4b4c-46cd-8e8d-7c6757839707','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','160','[类]com.healthboot.controller.MemberController[方法]findPage'),('a1224af0-b22b-4bea-b21a-63dcdbe3c20e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','331','[类]com.healthboot.controller.AddressController[方法]findPage'),('a1230ef3-23e4-44a8-9ce5-c6faafe054ef','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','170','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('a12c7e3c-bd44-4425-8ebb-4c162306ee0d','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','122','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('a133f84f-c44e-4cd6-90a4-2bfabbc6e601','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','144','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('a14510e8-09f6-4a5b-8088-7007bc0b3387','admin','pighome','2026-03-16',NULL,'127.0.0.1','/followup_task/myList','14','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('a18f794e-d469-436b-b227-37fbf0d2c56e','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','132','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('a1ae9abf-45d0-4d32-8088-a7e8d972e080','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/managerWorkload','33','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('a1b73d8d-edf5-4d82-8573-095a95a1d5aa','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','5040','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('a1fcffc7-a351-4182-b170-75a2b983ad00','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','50','[类]com.healthboot.controller.MemberController[方法]findPage'),('a25b3352-3574-4c3e-8453-0e7c59c33523','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','43','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('a26f7d6a-5e80-44db-a7c6-27b9271bf317','admin','pighome','2026-03-16',NULL,'127.0.0.1','/consult/manager/sessions','12','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('a295d4ac-b571-4e36-8a26-c8738f6aba27','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','135','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('a2b95a25-f839-4160-92f6-3325fcb9b816','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findPage','176','[类]com.healthboot.controller.UserController[方法]findPage'),('a2cce26a-ae3c-47b4-b57e-b09087bedea2','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','379','[类]com.healthboot.controller.AddressController[方法]findAll'),('a39abd86-d136-4295-8940-d8f2717a86cd','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','368','[类]com.healthboot.controller.FoodController[方法]findPage'),('a3e81db5-b7e1-4f0c-ac4f-8a40a20445c3','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','74','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('a41484a8-e55c-45b5-88ec-0eac66c514d2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','6','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('a468ba9f-7dbd-4988-9c09-7f0b8c6d32c1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberReport','38','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('a470b9f9-a9a3-4161-87ed-351b9b2b2edf','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findAllRoles','76','[类]com.healthboot.controller.UserController[方法]findAllRoles'),('a4adc283-6d61-4407-ac3f-9c3b480fd071','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/delete','554','[类]com.healthboot.controller.AddressController[方法]delete'),('a4f0b3c4-0fb9-4d59-b114-36cf6c8d7859','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getPerosnCount','13','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('a57e470f-9be1-48ad-9d90-f53c096368a1','admin','pighome','2026-03-14',NULL,'127.0.0.1','/permission/findPage','15','[类]com.healthboot.controller.PermissionController[方法]findPage'),('a5de4248-c27e-45a7-9b96-ff23ef94993f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','174','[类]com.healthboot.controller.AddressController[方法]findPage'),('a609dd22-0767-45b1-b60c-2adaf75cbfb2','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/address/findAll','347','[类]com.healthboot.controller.AddressController[方法]findAll'),('a6260653-fc5b-4639-93e5-2dcda2e6e63a','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/edit','2048','[类]com.healthboot.controller.RoleController[方法]edit'),('a68ced68-93ad-44ca-ac46-3671271fe67a','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','91','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('a69a4b49-59fb-4986-93c2-20fdbeb666a5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','14','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('a7177b52-1dd9-44cd-b176-5c875e4acaf4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','374','[类]com.healthboot.controller.AddressController[方法]findPage'),('a776e8a9-c3ad-460b-ad2a-c701ff6fc70e','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','835','[类]com.healthboot.controller.UserController[方法]getUsername'),('a7963472-fed4-46ae-a76e-71c3b1d6ed46','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','121','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('a7cecf82-5db4-4f09-9f6c-abe37ea81071','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/managerWorkload','25','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('a7e97ee5-075b-4625-8394-cae6cc5e532b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('a9aec709-4449-47c4-a834-275fdd35b9f4','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','85','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('a9bacbee-8067-450a-8b1d-da47f8fa85fd','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/edit','703','[类]com.healthboot.controller.UserController[方法]edit'),('a9fbc0a2-965a-40c4-aa57-91a69e72adfe','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/delete.do','165','[类]com.healthboot.controller.CheckitemController[方法]deltetByid'),('a9fda3fc-0dad-486a-bdc7-7b53e84ae8e6','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('aa0e29b1-8750-4ae1-9450-1b19604d20cf','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','244','[类]com.healthboot.controller.AddressController[方法]findAll'),('aa32a3f3-9639-47ce-b5da-308ee02e996e','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getBusinessReportData','398','[类]com.healthboot.controller.ReportController[方法]getBusinessReportData'),('aa62fcc5-9ede-40ac-8b36-44678fb57144','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','115','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('aa816022-f883-4661-a678-70a19e348d52','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','288','[类]com.healthboot.controller.FoodController[方法]findPage'),('aab23957-110a-4b06-a78d-5696f8f8f0c2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','91','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('ab037988-f682-4dc8-94ee-a5fd32d5c606','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','12','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('ab103352-322c-4db7-b236-a0125cd1eb94','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','22','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('ab380a26-cb3e-4994-af00-58a09cd13337','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/spuLog/findAll','207','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('ab58aca0-508c-49c0-a206-d4e01fd114b4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','14','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('ab6f5f54-daec-40fe-b9d9-5e3d1fa947ba','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/managerWorkload','8','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('aba0cb3d-b911-4f4c-88b0-6e462b3d38e7','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','135','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('abd560fa-c146-40bd-b4cd-b1d24794ee72','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','223','[类]com.healthboot.controller.MemberController[方法]findPage'),('ac0e0dc7-a7e7-4d28-9eb3-8c272703f600','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','913','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('ac5109b4-2755-4b4d-be87-d7d4e755e136','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/food/findPage','505','[类]com.healthboot.controller.FoodController[方法]findPage'),('ac531e21-0a26-4e43-ac40-f13fcb3541a1','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','437','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('ac9af08a-d043-49da-990d-33eb6c8b1749','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','10','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('acab4d76-3d96-4154-ad52-9d67261d995d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','1131','[类]com.healthboot.controller.UserController[方法]getUsername'),('acff30e9-7afa-4132-a140-13e6a348bee2','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','116','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('ad3577ca-a19e-49fc-be34-d449db70b35c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/spuLog/findAll','7','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('ada45656-0fac-4f11-8ab6-88c6efc9b7b6','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','479','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('adc0d2c2-1d0f-4968-8778-9416320a91df','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','376','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('adc928cd-b457-4796-9013-3b75fb5ef885','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('ae0cdc07-8ba5-49b8-aa17-cb5faa2781c4','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','115','[类]com.healthboot.controller.MemberController[方法]findPage'),('ae14c887-c93b-480f-b3fa-d90ddedf1719','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','73','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('aefa3b3f-ebcb-406c-9b06-4f1b6cb32da4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','6235','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('af1a7af5-8a8c-4d30-ac35-493baa942ae0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getAllMenus','5','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('af23c6d4-484d-420a-a0ab-3b25b85be4c4','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','941','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('af2f5f59-58ab-41f8-8c8b-54b9d67fc89b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','413','[类]com.healthboot.controller.AddressController[方法]findPage'),('af82abb7-18ff-40a4-aa7d-99d6e4c5948e','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','141','[类]com.healthboot.controller.CheckitemController[方法]add'),('afc14521-9a33-4ed3-9b25-ed0bf20b4e6c','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/edit.do','136','[类]com.healthboot.controller.CheckitemController[方法]edit'),('afccf2ec-78a9-4bee-95a2-7c8e89cddaa0','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','1007','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('b039f372-f3c1-48bb-83da-b81be38ac334','admin','pighome','2026-03-15',NULL,'127.0.0.1','/order/findLookedPage','47','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('b11b9fb8-2a8b-40a9-81f0-2f13902cd319','admin','pighome','2026-03-14',NULL,'127.0.0.1','/permission/findPage','10','[类]com.healthboot.controller.PermissionController[方法]findPage'),('b1497d23-e9d2-492f-aa11-eac5c46a449e','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/add','505','[类]com.healthboot.controller.UserController[方法]add'),('b183c99b-0689-4a93-ac6a-9e638a58e28e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','455','[类]com.healthboot.controller.MemberController[方法]findPage'),('b1dfad36-6600-4c5f-89b0-6592d7a368b0','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','6','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('b2065c2f-ceea-4743-b7de-ec4601afef0a','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','82','[类]com.healthboot.controller.SetmealController[方法]findPage'),('b265fc62-3017-4837-bd94-26f25986d4c0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/consult/manager/sessions','36','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('b2891606-b431-48d5-a326-369fff21afe3','admin','pighome','2026-03-16',NULL,'127.0.0.1','/scheme/findPage','23','[类]com.healthboot.controller.SchemeController[方法]findPage'),('b2cb4c5b-f20e-4aa5-8413-c70a131ec236','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','359','[类]com.healthboot.controller.SportController[方法]findPage'),('b31a3973-f002-4a56-af42-ae8ba2a1ccc8','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','3','[类]com.healthboot.controller.UserController[方法]getUsername'),('b33d27f6-006a-4fb6-8107-44726430da92','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/upload','1991','[类]com.healthboot.controller.AddressController[方法]upload'),('b371c64b-4941-40ea-a391-e0f208910fa2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','88','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('b394b368-266e-4afb-bbf0-46a87b8c4675','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','365','[类]com.healthboot.controller.AddressController[方法]findAll'),('b3b76adf-4f5f-4216-9cc6-131ec4f7153d','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getSetmealReport','128','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('b3bcdf88-767c-4eaa-a2b5-d6c2ce6cb563','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getSetmealReport','37','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('b3ea1e3d-0c90-40bf-9b1d-5060aa8aae20','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','111','[类]com.healthboot.controller.MemberController[方法]findPage'),('b3f4a5bf-3d27-4cbf-a5b8-93c6bbd7af01','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','406','[类]com.healthboot.controller.AddressController[方法]findPage'),('b4201db9-4bcc-4812-a849-6916e23371fd','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','25','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('b45c07bd-6b78-4be4-8efc-11b3b045543a','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','280','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('b46dd3be-17e6-4a47-ad13-ee6cbfd09476','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','166','[类]com.healthboot.controller.MemberController[方法]findPage'),('b485a3ae-cf9c-4c3a-b95b-f9890cd95836','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','24','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('b4f6ada4-9a73-45a8-b6d9-6c51ad9f582b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findAll','453','[类]com.healthboot.controller.AddressController[方法]findAll'),('b54b8ff3-8990-47df-bfda-c56d1d80b5ec','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/member/findPage','173','[类]com.healthboot.controller.MemberController[方法]findPage'),('b596d140-1220-438e-a565-221883d8748f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/doctor/list','6','[类]com.healthboot.controller.ResourceManageController[方法]doctorList'),('b5c97cbc-0af5-49db-806b-4c3eca9050ad','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','7','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('b62bc455-456c-42ff-992c-8bf5ed4a6c63','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/log/list','37','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('b66accad-4055-4d4f-81f4-cb56f9ce3a86','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/log/list','40','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('b75c260b-60db-46c6-9897-a4d0774f3efb','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','460','[类]com.healthboot.controller.SportController[方法]findPage'),('b7c49a96-861d-4975-a8fb-fd295b5fc5a2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/peopleclass/findPage','17','[类]com.healthboot.controller.PeopleClassController[方法]findPage'),('b7c4ca20-8ceb-431a-941f-3592aed323fe','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','901','[类]com.healthboot.controller.UserController[方法]getUsername'),('b803b495-baf3-4e5c-8fc3-565d6374b067','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPage','379','[类]com.healthboot.controller.RoleController[方法]findPage'),('b852b94c-2832-4e57-9219-a6d50ccac813','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','2075','[类]com.healthboot.controller.MemberController[方法]findPage'),('b85d1601-64ac-4530-a967-11b0c6463cc7','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findPage','559','[类]com.healthboot.controller.AddressController[方法]findPage'),('b8993610-76e4-40b8-b085-c63ab1b14345','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','145','[类]com.healthboot.controller.MemberController[方法]findPage'),('b8bc09cc-6b81-4bf4-a5ee-752c32a1884c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','14','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('b8cecf50-0ff6-425f-ae37-7095f40237fb','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','21','[类]com.healthboot.controller.UserController[方法]findPage'),('b94b55bd-d9fa-421f-94e6-837b23f82235','admin','pighome','2026-03-16',NULL,'127.0.0.1','/followup_task/myList','19','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('b9d7d216-3114-4dd0-8c89-3494a1352346','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','3626','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('ba4b0508-ab97-41c0-b0f5-6a0c589c7c51','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('ba5fd1d8-0451-4fbf-84bb-100d0ad822a9','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','232','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('ba8c970d-2a31-49f7-9487-7cfa5af4d718','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','128','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('ba992f44-b4da-4c24-a524-862678343ef7','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','156','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('bb3f4df6-96b3-4043-aeda-e6b942ebc2e4','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','86','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('bb86464f-035b-4c47-a889-8348f01e795e','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','335','[类]com.healthboot.controller.AddressController[方法]findPage'),('bbb9d7ec-d108-41ca-b239-c31cae14f894','admin','pighome','2026-03-15',NULL,'127.0.0.1','/address/findPage','11','[类]com.healthboot.controller.AddressController[方法]findPage'),('bc230507-1a04-4474-b9a6-9afb150914c5','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','36','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('bc8e4a32-bfd5-4d0b-bc04-1dc936dd3dc2','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','7','[类]com.healthboot.controller.MemberController[方法]findPage'),('bcb75f6e-45dc-4f0d-af0e-1a8860a79ab8','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','379','[类]com.healthboot.controller.UserController[方法]quit'),('bcd22465-be3a-45ac-876e-3cecbbe6e887','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmealupload','1849','[类]com.healthboot.controller.SetmealController[方法]upload'),('bcf0e957-691b-4486-8888-7a91ddfc872a','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','218','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('bd2b3cb7-8ee8-4e4d-bf5e-bbac0cfed64a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','9','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('bd935306-7466-4e47-b9c4-8052e0b98e7f','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('bde736f9-9e18-4bef-bccb-f91511bb0b28','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','890','[类]com.healthboot.controller.AddressController[方法]findPage'),('bedcf806-66ad-4fe9-aa10-bdcbc58c91d9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','951','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('bf4eea5b-dd24-45c0-b419-c89f21d61d4d','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','231','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('bf59174f-ec2c-40a8-95ac-bd10af02e23c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','314','[类]com.healthboot.controller.SportController[方法]findPage'),('bf856f1f-c57b-4b22-b17c-52de6437d2ba','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','60258','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('c07efd9b-92bc-4ca2-8792-5c627a9df144','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/prompt/list','13','[类]com.healthboot.controller.AiGovernanceController[方法]promptList'),('c0a206f2-ca11-47b8-8168-8d1364a118f2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','832','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('c0e2a85f-1cb5-4e43-ad39-4d3a5357f5c5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','390','[类]com.healthboot.controller.AddressController[方法]findPage'),('c0e40dd0-a566-4aab-9b7a-796c407b8b68','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','77','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('c0f9e81c-11f9-4535-b8db-c4700f11f503','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('c16bb719-526a-4e19-bded-4b911b205179','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','2584','[类]com.healthboot.controller.MemberController[方法]findPage'),('c1c9eb8b-3c66-491a-b970-4ffc4b23ebfd','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findRoleIdByUid','69','[类]com.healthboot.controller.UserController[方法]findRoleIdByUid'),('c2014264-bdd3-45c9-b25d-431c6f25a6c9','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','433','[类]com.healthboot.controller.SetmealController[方法]findPage'),('c2243396-6588-48f8-867e-53d2d6f94a27','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','1729','[类]com.healthboot.controller.AddressController[方法]findPage'),('c239136d-7040-4d8c-ba3a-9432656f0894','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','188','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('c252b470-62c5-47da-9f63-1bb7ea86e1aa','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','21','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('c2ce0eb6-fc6b-4a1c-a89c-7faff8d0d6be','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','60','[类]com.healthboot.controller.UserController[方法]getUsername'),('c2e45111-0e0b-49ac-94c2-46b74a391463','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','1042','[类]com.healthboot.controller.UserController[方法]getUsername'),('c342778e-f637-4e4b-8aa7-a6e160222dcd','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','233','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('c360e25b-ee25-43a0-be0a-ed0267ad42c7','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','71','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('c36df6be-7c90-4e0a-9997-432e58576dba','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','150','[类]com.healthboot.controller.SetmealController[方法]findPage'),('c3a4f8a6-92c1-470e-b1d7-eea56932f0a9','admin','pighome','2026-03-16',NULL,'127.0.0.1','/order/findLookedPage','18','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('c4298c7e-2427-4b00-8128-2ef74d6f58b4','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findPage','418','[类]com.healthboot.controller.RoleController[方法]findPage'),('c470d3e5-26a1-4fc2-b8e5-c97367a26700','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findAllRoles','68','[类]com.healthboot.controller.UserController[方法]findAllRoles'),('c49a106d-a852-4d6f-b91d-488744b2fd0f','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','1066','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('c4a3129f-f2d2-4e61-a0aa-cb8095af20e2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/prompt/list','12','[类]com.healthboot.controller.AiGovernanceController[方法]promptList'),('c4ad2314-b06d-4425-af4a-c5f5c50968a8','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','819','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('c4eafcef-9588-48c1-a22a-ef56f0578e46','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','7','[类]com.healthboot.controller.UserController[方法]findPage'),('c526a607-7313-439a-848d-24031b86f3f0','admin','pighome','2026-03-14',NULL,'127.0.0.1','/report/health/audit/list','36','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('c59ec146-5b41-4192-a711-b786208bae77','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ai/governance/log/list','20','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('c59fc273-afce-4bb1-88a2-988c4c08c3ef','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','102','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('c5b6fcb3-5ced-4c00-8797-e6f8a76d37fc','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','360','[类]com.healthboot.controller.AddressController[方法]findPage'),('c5fc74e0-e5bb-472c-a014-d5f81938e2e3','admin','pighome','2026-03-14',NULL,'127.0.0.1','/role/findPage','17','[类]com.healthboot.controller.RoleController[方法]findPage'),('c61eb9ca-8da7-4c54-bf19-5526b67e3f7b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/statusEdit','380','[类]com.healthboot.controller.OrderController[方法]statusEdit'),('c6744796-a155-4fbb-a46a-96920cc424eb','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','142','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('c70f2329-9f21-4798-b5d7-f8a916628673','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/managerWorkload','12','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('c76f2c94-a626-48e9-ac35-785fbde1b194','admin','pighome','2026-03-16',NULL,'127.0.0.1','/sport/findPage','18','[类]com.healthboot.controller.SportController[方法]findPage'),('c7ee942c-c448-4a90-a788-c724a413eacc','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','136','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('c8b3edaa-6450-4566-a278-13f513165e6d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','8','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('c91fba8b-04e5-4f90-bab4-7d6fcaf4d302','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','345','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('c93105d6-035d-4c9d-a153-c107ad18e8c8','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','141','[类]com.healthboot.controller.CheckitemController[方法]add'),('c94577c4-6208-4fd0-8463-36175d8122d6','admin','pighome','2026-03-14',NULL,'127.0.0.1','/report/getSetmealReport','31','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('c9561724-ee0f-4822-8051-ca3ed9025024','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','210','[类]com.healthboot.controller.MemberController[方法]findPage'),('c96c90b5-c701-4812-9ee6-80bf0a3428b6','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','222','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('c97bff40-dfc2-437e-a44f-b2db4174072e','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','290','[类]com.healthboot.controller.SetmealController[方法]findPage'),('c9e77d73-6993-41c1-a9eb-cf82fbcffd13','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','148','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('c9f73032-de96-4d5b-af10-bee90f3a95ac','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','829','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('ca7410cc-1cd8-444a-a25a-50138c99169f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberAgeReport','9','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('ca76a50a-dfff-430a-bd77-ce2977866c4e','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','13','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('cafaaa54-bc81-486e-ac17-365e28bacbb2','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/delete','282','[类]com.healthboot.controller.AddressController[方法]delete'),('cb642c35-b08f-48ec-ad56-9d1e27e8e64c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/doctor/list','7','[类]com.healthboot.controller.ResourceManageController[方法]doctorList'),('cbb9fb3c-82fd-434a-ba61-59b702726c41','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('cbdc36f2-c109-4752-a960-3caff6efc23f','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkitemfindPage','16','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('cc02c61d-27e5-465a-b3f3-4b22e3228c7b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','81','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('cc7539dc-65a4-4fd3-87be-5639c7cb010b','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','603','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('ccb9f9a1-3512-469e-aa18-8bd74456f6a7','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','97','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('ccd3cbba-c130-47c3-86ae-3d5b8ed9c68a','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/findPermissionIdByrid','408','[类]com.healthboot.controller.RoleController[方法]findPermissionIdByrid'),('ccfda6de-2faa-4031-b091-3713078484cd','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','79','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('cd935b11-b871-4019-b2f1-bc05ce000cab','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkgroup/findPage','18','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('cdd13a8e-f56d-4cc4-9b85-8bef8ba480c0','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','138','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('ce209707-d456-4aaa-8969-894de84073c8','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findUpdate','349','[类]com.healthboot.controller.AddressController[方法]findUpdate'),('ce35daa9-5b9b-43cf-9070-203fca56cda9','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/cancelReasonStats','55','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('cecbe1af-0d66-4d6b-8d1d-93b4bdc3e643','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','8','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('ceedad65-645f-43db-a906-05015aacf2dc','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','4','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('d0769fd8-7e50-4796-9699-067e65cc65e3','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','76','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('d07badb0-c58a-4172-9318-038075b328f8','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','118','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('d0f84050-233c-4726-8bd4-e716bb30cbe3','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findSportById','302','[类]com.healthboot.controller.SportController[方法]findSportById'),('d0f8fc95-1e53-4aea-881d-44dec57275a3','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','5','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('d118f1f0-500f-4b0e-bf80-be1e9d71daa0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','10','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('d15e27b4-1b80-4f69-b16a-714c7fac7f09','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','287','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('d15f90f8-7890-40b1-b261-632a0035aa6a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','21','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('d17e9139-c480-41b9-98cb-046a302dce97','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','260','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('d1c420c1-89a4-4308-8ba7-ed0bb9dc4578','admin','pighome','2026-03-16',NULL,'127.0.0.1','/advice/audit/list','54','[类]com.healthboot.controller.AdviceController[方法]auditList'),('d1d45996-8278-4b1f-ba62-e66ef9576ba5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ai/governance/prompt/list','27','[类]com.healthboot.controller.AiGovernanceController[方法]promptList'),('d27dfe5a-7f3e-4068-8934-5f16fb3466c8','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','225','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('d2f77876-8da8-4c54-a681-725306a0e2c8','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/health/audit/list','5','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('d2ff1432-0763-4cc7-8b42-df45b0a7974f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','129','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('d36e4a67-a04f-4773-b765-4ba7d912bb7e','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','49','[类]com.healthboot.controller.MemberController[方法]findPage'),('d39e1f0d-37ce-405c-bcb8-e5ac2aa5c684','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','182','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('d417c0ef-c38d-4afa-b491-c0141ba37d70','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('d495aea4-5132-48c4-91a8-5651ab90ae4d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/department/all','11','[类]com.healthboot.controller.ResourceManageController[方法]departmentAll'),('d4b2223a-fdcd-425b-9c86-8a6b344981d0','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getSetmealReport','78','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('d57c7700-7c22-43ef-a799-86aeef1079e8','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','720','[类]com.healthboot.controller.UserController[方法]getUsername'),('d58c54e0-65c0-4eaa-82af-198d47ec584a','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findPermissionIdByrid','351','[类]com.healthboot.controller.RoleController[方法]findPermissionIdByrid'),('d60a1e03-51ad-421f-8aa0-f4f12070d42b','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','13','[类]com.healthboot.controller.UserController[方法]getUsername'),('d60b438f-2d8d-4d41-8532-65b3e42897dd','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/edit.do','128','[类]com.healthboot.controller.CheckitemController[方法]edit'),('d6852ac3-6fab-481b-a403-da599c2868e0','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','4','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('d6bb771c-f9ac-4684-98fe-514bf23fb91f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','425','[类]com.healthboot.controller.AddressController[方法]findPage'),('d70e93c6-c8ac-4539-98cf-5f0644cdf26a','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','126','[类]com.healthboot.controller.SetmealController[方法]findPage'),('d7442a44-7703-473a-acbf-5c69999efcad','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397622','[类]com.healthboot.controller.AddressController[方法]findAll'),('d7ac4498-1852-43c5-9b81-9468f06f1684','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/role/edit','9059','[类]com.healthboot.controller.RoleController[方法]edit'),('d7b06dfb-7b02-4661-bd4f-5314ecf41f25','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','396277','[类]com.healthboot.controller.AddressController[方法]findAll'),('d7def255-9b8e-4c3a-9fa7-e3d19a013eac','admin','pighome','2026-03-15',NULL,'127.0.0.1','/user/getAllMenus','3','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('d7ed304c-aba7-4dc9-9b5d-0e0e099e0242','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','189','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('d7f97850-d820-42a9-8b62-5e10a9c5495f','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','44','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('d80fdc12-004d-4a2c-9f81-0bb59e73b681','admin','pighome','2026-03-14',NULL,'127.0.0.1','/setmeal/findPage','12','[类]com.healthboot.controller.SetmealController[方法]findPage'),('d833abc7-70ab-4c67-a725-cf267eb90764','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','5','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('d85d4258-d5cd-4ad9-8c8d-b2f41d24cede','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/cancelReasonStats','23','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('d8a9a44e-400d-4d27-a36b-911cb3a0c9ed','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','28','[类]com.healthboot.controller.UserController[方法]getUsername'),('d8b68b1f-9e1b-49ee-8fcf-a7d8c8ae5f65','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','32','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('d9104c27-d712-4369-9af7-e26314ed1c7f','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/findPage','7','[类]com.healthboot.controller.UserController[方法]findPage'),('d9719834-9126-429d-90e6-2b045c6fa323','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','277','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('d973583e-c749-42b9-93ab-2fd643249c5d','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/edit','1058','[类]com.healthboot.controller.AddressController[方法]edit'),('d98bfac7-4b44-49db-a530-1dbb7a2adb62','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('d9fb1c6a-c1ee-44d6-93cc-bb85978e53e0','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','319','[类]com.healthboot.controller.AddressController[方法]findAll'),('da242aeb-52b8-4aa5-8643-6b0c658e5330','admin','pighome','2026-03-16',NULL,'127.0.0.1','/consult/manager/sessions','39','[类]com.healthboot.controller.ConsultController[方法]managerSessions'),('da65ad8e-119c-4108-960c-476668eb11d5','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findPage','250','[类]com.healthboot.controller.UserController[方法]findPage'),('da677cd9-be26-43b7-a076-5eaad9ffbd5a','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397971','[类]com.healthboot.controller.AddressController[方法]findAll'),('daa427b3-0fdf-4b5c-9c75-ea019e178a6a','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','3','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('dac2255f-cbdf-4536-813b-3eb9c0aa0467','admin','pighome','2026-03-16',NULL,'127.0.0.1','/food/findPage','24','[类]com.healthboot.controller.FoodController[方法]findPage'),('dad331ab-d906-4179-9167-4f57cb508016','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','8','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('dae08027-97c0-4aa0-936d-7892175032ba','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','88','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('dae2692b-a3c7-483e-887d-cad8b49ac751','admin','pighome','2026-03-16',NULL,'127.0.0.1','/systemSetting/list','20','[类]com.healthboot.controller.SystemSettingController[方法]list'),('db2460e6-f5ab-45f3-9c69-eaecd203e04c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','397','[类]com.healthboot.controller.AddressController[方法]findPage'),('dbc846eb-38e9-4bf7-9395-e0d7a255891b','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','6563','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('dc12cf2a-5be3-4ef2-8378-e21697e0cb51','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','177','[类]com.healthboot.controller.UserController[方法]getUsername'),('dce4833c-bca6-4df7-8e6c-ad28d03fd1a0','admin','pighome','2026-03-14',NULL,'127.0.0.1','/setmeal/findPage','22','[类]com.healthboot.controller.SetmealController[方法]findPage'),('dd42491f-cb14-438d-8a6b-2229525b393e','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getSetmealReport','38','[类]com.healthboot.controller.ReportController[方法]getSetmealReport'),('dd492337-df6a-4de1-a0da-8c7a8f34356c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmealupload','440','[类]com.healthboot.controller.SetmealController[方法]upload'),('dd5b2717-e957-4e06-81c5-e6cacaa8b59c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findPage','18','[类]com.healthboot.controller.AddressController[方法]findPage'),('de1b47f5-8f1e-46cf-b6b2-a84df7a104ac','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/food/findPage','487','[类]com.healthboot.controller.FoodController[方法]findPage'),('de493536-7f89-4c01-8835-92c31f3940c5','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','949','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('decf3d80-0940-4830-b3db-379241512a96','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','222','[类]com.healthboot.controller.SportController[方法]findPage'),('dee835c2-264a-42a2-908d-5bb9e24dedf4','admin','pighome','2026-03-15',NULL,'127.0.0.1','/member/findPage','72','[类]com.healthboot.controller.MemberController[方法]findPage'),('df25c02d-e5c6-44b6-b124-a5f548664485','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','5642','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('df26bd43-3c29-4bbc-b07b-bfcb0bc787b9','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('df4dec35-58fa-405c-8c12-a56c5270dfb9','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/report/getMemberAgeReport','217','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('df956730-06f7-437a-9fef-667913de5d92','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ai/governance/sensitive/list','11','[类]com.healthboot.controller.AiGovernanceController[方法]sensitiveList'),('dfbe2ec9-01c0-4f0c-b409-36eb5708ef83','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','738','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('e00b870a-75a6-4bd2-bc24-7a18e1d7be05','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/edit.do','1436','[类]com.healthboot.controller.CheckGroupController[方法]edit'),('e05e0483-1a50-4fd7-87e9-32cd605404e5','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/role/findAllMenus','315','[类]com.healthboot.controller.RoleController[方法]findAllMenus'),('e07d9f5a-66df-462b-be7e-2e5eba3e18df','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','377','[类]com.healthboot.controller.FoodController[方法]findPage'),('e0f4cbce-57cf-4684-842f-a7726ef97748','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','72','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('e1066665-ed20-4224-8c17-cf4bf8a6c3f4','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','1164','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('e3484f9f-ddfb-4034-818c-00dba97584dd','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','61','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('e36fe26b-9839-46ef-80be-4d46019904b8','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','397692','[类]com.healthboot.controller.AddressController[方法]findAll'),('e3817393-e1f9-463d-a16d-8ba01a0199e7','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/address/findPage','251','[类]com.healthboot.controller.AddressController[方法]findPage'),('e3990c8a-1d92-4493-869d-8c7ddccb3fac','admin','pighome','2026-03-16',NULL,'127.0.0.1','/order/findLookedPage','73','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('e3a87b50-e10c-4dfa-8635-ea2bf4e6c82b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findMemberByIds','2','[类]com.healthboot.controller.MemberController[方法]findMemberByIds'),('e3b80f1d-de88-492e-b865-2d8076fe5c1a','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','110','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('e3fc65ef-e080-49b9-a243-37dffffbdcff','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findAll','442','[类]com.healthboot.controller.AddressController[方法]findAll'),('e47eb168-90b5-4829-a21c-464b062a2fe0','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','647','[类]com.healthboot.controller.UserController[方法]getUsername'),('e47ef1ed-7ac9-4fb9-aa62-340377552009','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/member/findPage','196','[类]com.healthboot.controller.MemberController[方法]findPage'),('e53a22dc-088d-4104-a4b7-04f49ac2b1a0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkgroup/findPage','33','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('e58668df-75ec-4c4b-899c-0dc27b5cc02d','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/getPerosnCount','6','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('e5a0d7db-17dd-4821-93a7-b664062850bb','admin','pighome','2026-03-15',NULL,'127.0.0.1','/food/findPage','9','[类]com.healthboot.controller.FoodController[方法]findPage'),('e5c84b61-3328-411b-88cc-1e9854068acb','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','98','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('e5e87d50-20ad-4d07-9f79-08e04ed7e62d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','570','[类]com.healthboot.controller.SportController[方法]findPage'),('e60c07ab-8ef1-49d3-8427-a62535c9742b','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/report/getMemberReport','744','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('e6676d08-84cc-4ab9-9484-0f6616532f56','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','396760','[类]com.healthboot.controller.AddressController[方法]findAll'),('e66ae0ed-af6a-440c-80c8-15b01e2490e3','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','128','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('e6fd2d2d-e73a-49fd-b859-192f7a8c659a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/followup_task/myList','37','[类]com.healthboot.controller.FollowupTaskController[方法]myList'),('e6fd7c1d-6b64-4f97-9c32-c588db2814c5','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','38','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('e71e1036-8679-4e75-9785-c28e8b7e47e7','admin','pighome','2026-03-15',NULL,'127.0.0.1','/ai/governance/log/list','18','[类]com.healthboot.controller.AiGovernanceController[方法]logList'),('e734ab59-a511-4a4e-bc44-31190c2b6e14','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkgroup/findPage','49','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('e77e37e8-5728-42f8-8d69-52c60f088863','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','259','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('e7a5bf03-9822-4f16-895c-6f91a2de06d3','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','335','[类]com.healthboot.controller.FoodController[方法]findPage'),('e7bcc0a9-6485-4655-99e4-4f8cfa08d89d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/notification/log/list','15','[类]com.healthboot.controller.NotificationController[方法]sendLogList'),('e8030562-1d2c-458e-917c-7f0c05acd6e4','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','365','[类]com.healthboot.controller.SportController[方法]findPage'),('e83ec2ce-c822-4e2e-836c-3d8edffe8a49','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getUsername','592','[类]com.healthboot.controller.UserController[方法]getUsername'),('e866b83f-4f09-4c52-8c6f-0f46f19510e2','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','398412','[类]com.healthboot.controller.AddressController[方法]findAll'),('e9746f73-719d-4d07-946a-79abd78339aa','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findUpdate','414','[类]com.healthboot.controller.AddressController[方法]findUpdate'),('e9dd9c8b-339e-41e8-88fb-f84b633aaba0','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','408','[类]com.healthboot.controller.SetmealController[方法]findPage'),('ea14ae0e-79d6-495c-bfa4-55adf4fba8f5','admin','pighome','2026-03-16',NULL,'127.0.0.1','/peopleclass/findPage','38','[类]com.healthboot.controller.PeopleClassController[方法]findPage'),('ea7c5650-d155-4be0-ad54-7853311750af','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','150','[类]com.healthboot.controller.MemberController[方法]findPage'),('ea8a51b6-bff2-4867-b460-b52974e2105e','admin','pighome','2026-03-14',NULL,'127.0.0.1','/menu/findPage','21','[类]com.healthboot.controller.MenuController[方法]findPage'),('eadae2f7-d44a-4ad9-9641-8d6d1b79de23','admin','pighome','2026-03-15',NULL,'127.0.0.1','/address/findPage','77','[类]com.healthboot.controller.AddressController[方法]findPage'),('eb0b1203-2ad9-4824-b827-19d3546a7cf4','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','1231','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('eb302f47-ae83-4d87-bb15-a0f9837a762c','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findAll.do','316','[类]com.healthboot.controller.CheckGroupController[方法]findAll'),('eb6dfe38-e54a-42ca-b839-1fe925296577','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','452','[类]com.healthboot.controller.SportController[方法]findPage'),('ebd876dd-510d-40a2-ab3c-830684c7f8b2','admin','pighome','2026-03-16',NULL,'127.0.0.1','/sport/findPage','8','[类]com.healthboot.controller.SportController[方法]findPage'),('ec06ff3b-f2bc-4b9c-b40c-94b6d23e88ad','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','12','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('ec931d1e-a2ec-4d97-a7d6-2165b36bbddc','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/sport/findPage','374','[类]com.healthboot.controller.SportController[方法]findPage'),('ecaf6fbb-c2fa-4cd5-875d-0b124391009b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','385','[类]com.healthboot.controller.AddressController[方法]findPage'),('eccbee31-4d70-4edb-adff-f57e4651dcb1','admin','pighome','2026-03-15',NULL,'127.0.0.1','/resource/schedule/list','4','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('ed2fdab0-fdb2-4290-af3d-c268396ce9ec','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','339','[类]com.healthboot.controller.FoodController[方法]findPage'),('ed33ccf1-e1e7-4a79-8184-c43037b5236c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/audit/list','29','[类]com.healthboot.controller.ReportController[方法]healthReportAuditList'),('ed92f87d-a3ee-4f13-8459-c66b1447303e','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findAll','21','[类]com.healthboot.controller.AddressController[方法]findAll'),('eda24900-5aa9-4e64-9aa4-86191d91e51a','admin','pighome','2026-03-16',NULL,'127.0.0.1','/order/findLookedPage','31','[类]com.healthboot.controller.OrderController[方法]findLookedPage'),('edc15f0c-da8f-4d45-b44a-76dbbbc4fe1d','admin','pighome','2026-03-16',NULL,'127.0.0.1','/peopleclass/findPage','43','[类]com.healthboot.controller.PeopleClassController[方法]findPage'),('ede1ef7b-f9b8-446f-8b50-6460c85188de','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberReport','10','[类]com.healthboot.controller.ReportController[方法]getMemberReport'),('ee8bb094-3d75-446c-bc22-a9d77017a4e4','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/metrics','26','[类]com.healthboot.controller.ReportController[方法]healthReportMetrics'),('ef8436a4-7680-443b-bb04-5b3ae60c2927','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/findAllRoles','78','[类]com.healthboot.controller.UserController[方法]findAllRoles'),('ef9742cb-c3e5-4e1d-b83f-73b1838293e2','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/address/findPage','628','[类]com.healthboot.controller.AddressController[方法]findPage'),('ef9fe39d-d170-4adb-b4ab-4bc76f9e4d29','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','229','[类]com.healthboot.controller.MemberController[方法]findPage'),('f02b568f-890a-40ae-8fe7-dfd8ac4274d7','admin','pighome','2026-03-16',NULL,'127.0.0.1','/peopleclass/findPage','9','[类]com.healthboot.controller.PeopleClassController[方法]findPage'),('f05046c0-8e3e-48ca-aef7-37d9e58541b6','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','2193','[类]com.healthboot.controller.AddressController[方法]findPage'),('f083edf3-494b-4b8c-b5c9-5b8f0bf88cd2','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/order/findByPageAndCondition','1143','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('f0bc29dd-49d2-4957-868c-35d0185ed89c','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkitem/add.do','146','[类]com.healthboot.controller.CheckitemController[方法]add'),('f0c99524-2774-42a6-a63f-b3723aad99c1','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','330','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('f0ef59a5-83ff-4fee-b35d-a4e509758678','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','121','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('f14d97db-bae8-4a30-ac74-b98945a07192','admin','pighome','2026-03-16',NULL,'127.0.0.1','/checkgroup/findPage','21','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('f1a4c8a7-995c-49e7-835a-b39181cdc639','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','246','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('f1fd44a7-ce3c-47ef-a2cc-08321c6ebc99','admin','pighome','2026-03-16',NULL,'127.0.0.1','/systemSetting/list','31','[类]com.healthboot.controller.SystemSettingController[方法]list'),('f2129832-5cfd-4549-8f89-8d6377916284','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','4','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('f303acc9-75c9-40de-a37d-cf326f46cbd1','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','336','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('f31e45cf-0855-4cbc-b442-0eef27d0e6f3','admin','pighome','2026-03-15',NULL,'127.0.0.1','/address/findAll','4','[类]com.healthboot.controller.AddressController[方法]findAll'),('f438f918-3862-491a-8f8e-0b27f43065ed','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/cancelReasonStats','69','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('f505e8b5-5172-4db3-bdd2-db568222d912','admin','pighome','2026-03-16',NULL,'127.0.0.1','/address/findPage','32','[类]com.healthboot.controller.AddressController[方法]findPage'),('f51ff905-58a8-4bd7-bafd-c80b2b692a78','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','1003','[类]com.healthboot.controller.AddressController[方法]findPage'),('f5409d6d-8ec7-45c0-b42d-de5ae0d56db9','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','4901','[类]com.healthboot.controller.UserController[方法]getUsername'),('f58add5b-6c4f-4ed5-ae17-85d0ace44d48','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/address/findAll','203','[类]com.healthboot.controller.AddressController[方法]findAll'),('f5eb893a-6caa-46bf-9579-269e16233455','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/member/findPage','221','[类]com.healthboot.controller.MemberController[方法]findPage'),('f5eeec96-6e24-431c-ab8b-18d596946d18','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/checkitemfindPage.do','304','[类]com.healthboot.controller.CheckitemController[方法]findPage'),('f62324ba-6ae0-4db3-a433-08037b7e9601','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','74','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('f647dcd1-fd55-49c2-9810-a2ae628ad723','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','154','[类]com.healthboot.controller.MemberController[方法]findPage'),('f649054e-cd91-45f6-b11c-a9d4175dfc14','admin','pighome','2026-03-14',NULL,'127.0.0.1','/member/findPage','210','[类]com.healthboot.controller.MemberController[方法]findPage'),('f68306e2-0ae7-46e4-8c73-7dc81adfb5b0','admin','pighome','2026-03-16',NULL,'127.0.0.1','/ordersetting/getOrderSettingByMonth','12','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('f7391b07-a0ee-4bc4-939f-2f4e63fda7cf','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','2298','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('f77a4f84-0bc3-4ab7-9468-76f7e3c1e1c3','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/food/findPage','347','[类]com.healthboot.controller.FoodController[方法]findPage'),('f7a0c78b-8615-41e8-8b75-75dfd1e417b5','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','157','[类]com.healthboot.controller.MemberController[方法]findPage'),('f8144a24-e4a5-47e5-9d1d-23bdf4a9f6a7','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','265','[类]com.healthboot.controller.AddressController[方法]findAll'),('f84e6a64-c373-4fc0-8bcc-669bd6af5b1b','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getAllMenus','860','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('f85538da-e0bc-4cd8-88f8-e732446bc6ae','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/schedule/list','11','[类]com.healthboot.controller.ResourceManageController[方法]scheduleList'),('f861e763-ba84-4fb0-9a20-639fb29c6fcd','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','303','[类]com.healthboot.controller.AddressController[方法]findAll'),('f8809cf2-e9f0-48e5-8e95-6b92a4965ef9','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','1268','[类]com.healthboot.controller.UserController[方法]getUsername'),('f88d9af4-2ef8-4cac-888e-f9d479bb840a','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','2','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('f893e6e5-9f63-4a84-a9d6-754fa6385748','admin','pighome','2026-03-14',NULL,'127.0.0.1','/user/getAllMenus','168','[类]com.healthboot.controller.UserController[方法]getAllMenus'),('f8d5109a-b328-4bee-981e-7a6f33db3236','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findAllSetmeal','410','[类]com.healthboot.controller.SetmealController[方法]findAllSetmeal'),('f8d5dfd2-50a9-492b-a326-68a93c91244c','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','148','[类]com.healthboot.controller.MemberController[方法]findPage'),('f94806a4-fa5a-433f-9e49-32363b357f57','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','413','[类]com.healthboot.controller.AddressController[方法]findPage'),('f9c300d8-cb8f-4b64-8d12-e8487e6e7b8d','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','92','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('f9c4728f-05de-4f88-8824-07f63b7232cb','admin','pighome','2026-03-15',NULL,'127.0.0.1','/report/getPerosnCount','5','[类]com.healthboot.controller.ReportController[方法]getPerosnCount'),('fa0cb56b-d1e5-4803-8874-5199bd3fa5ce','admin','pighome','2026-03-16',NULL,'127.0.0.1','/resource/doctor/list','7','[类]com.healthboot.controller.ResourceManageController[方法]doctorList'),('fa0fc126-e229-4d57-812f-4bbc7de26853','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findAll','384','[类]com.healthboot.controller.AddressController[方法]findAll'),('fa2587f2-9b73-4b5d-83e7-a1b743f3fb35','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','7927','[类]com.healthboot.controller.UserController[方法]getUsername'),('fa6ae4bb-8d1f-4854-9852-5334ba8a4641','admin','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','1123','[类]com.healthboot.controller.UserController[方法]getUsername'),('fa85d474-108f-4096-bcb3-e465983cb6c3','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','150','[类]com.healthboot.controller.SetmealController[方法]findPage'),('fa9cef32-9b28-45b1-8483-b1e6f1843b75','admin','pighome','2026-03-16',NULL,'127.0.0.1','/sport/findPage','37','[类]com.healthboot.controller.SportController[方法]findPage'),('fb04e863-7ec9-4632-ae93-fb5b8daf4b57','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','142','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('fb4b8779-bd88-495b-926e-e9086e3fd2e1','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','117','[类]com.healthboot.controller.SetmealController[方法]findPage'),('fb523ec8-1f69-4630-8a14-bf454594749b','admin','pighome','2026-03-16',NULL,'127.0.0.1','/peopleclass/findPage','48','[类]com.healthboot.controller.PeopleClassController[方法]findPage'),('fb78908b-cbfb-44ac-8ed6-8818101142ac','admin','pighome','2022-06-25',NULL,'0:0:0:0:0:0:0:1','/permission/findPage','570','[类]com.healthboot.controller.PermissionController[方法]findPage'),('fb921b84-8ea4-4a1a-8b48-e3ff06e43d69','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/member/findPage','157','[类]com.healthboot.controller.MemberController[方法]findPage'),('fbf69cf7-c7b2-4ae9-852a-e46d547f47c3','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','289','[类]com.healthboot.controller.AddressController[方法]findPage'),('fc272993-a196-459c-9489-7bd0ab7ae59f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/address/findPage','1520','[类]com.healthboot.controller.AddressController[方法]findPage'),('fccd919e-8835-4bf8-80d9-76c3e7eea07c','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/getMemberAgeReport','21','[类]com.healthboot.controller.ReportController[方法]getMemberAgeReport'),('fd45c6fb-0012-44a7-aebc-365b7ec2e6b1','admin','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/quit','433','[类]com.healthboot.controller.UserController[方法]quit'),('fd69ef00-3317-46be-ac9c-0c8596dc24b6','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/order/cancelReasonStats','17','[类]com.healthboot.controller.OrderController[方法]cancelReasonStats'),('fd75f5b9-56f1-4d41-ab5d-f583d118c589','admin','pighome','2026-03-16',NULL,'127.0.0.1','/report/health/managerWorkload','26','[类]com.healthboot.controller.ReportController[方法]healthManagerWorkload'),('fd852268-2d7a-4c39-adb2-5a483a41c636','yy','pighome','2022-06-28',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('fded20bb-8100-4f54-b6a3-9c6da20f9157','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/ordersetting/getOrderSettingByMonth','105','[类]com.healthboot.controller.OrderSettingController[方法]getOrderSettingByMonth'),('fe1d76be-7483-4eb8-8992-88674bf8050f','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/user/getUsername','0','[类]com.healthboot.controller.UserController[方法]getUsername'),('fe2345db-5dd2-4506-a4df-ce91b0287f8b','admin','pighome','2026-03-16',NULL,'127.0.0.1','/user/getUsername','69','[类]com.healthboot.controller.UserController[方法]getUsername'),('fe9ee6cc-f87d-466c-ac4e-b1e9fe7616f1','admin','pighome','2026-03-14',NULL,'127.0.0.1','/order/findByPageAndCondition','123','[类]com.healthboot.controller.OrderController[方法]findByPageAndCondition'),('feb13996-5589-4c67-8ae8-7a7edeb5bdb5','admin','pighome','2022-06-26',NULL,'0:0:0:0:0:0:0:1','/checkgroup/findPage.do','774','[类]com.healthboot.controller.CheckGroupController[方法]findPage'),('ff346cd7-1740-49b1-9643-a75e64cd5ab1','admin','pighome','2026-03-16',NULL,'127.0.0.1','/spuLog/findAll','14','[类]com.healthboot.controller.LogSpuController[方法]findPage'),('ff6f3706-74f8-4a5c-916a-2ea97e89d33a','admin','pighome','2026-03-14',NULL,'0:0:0:0:0:0:0:1','/member/findPage','80','[类]com.healthboot.controller.MemberController[方法]findPage'),('ffcca54f-007c-4d5a-abf1-e80dbdf4497b','yy','pighome','2022-06-27',NULL,'0:0:0:0:0:0:0:1','/setmeal/findPage','138','[类]com.healthboot.controller.SetmealController[方法]findPage');
/*!40000 ALTER TABLE `t_syslog` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_system_setting`
--

DROP TABLE IF EXISTS `t_system_setting`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_system_setting` (
  `id` int NOT NULL AUTO_INCREMENT,
  `setting_key` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL COMMENT '设置Key',
  `setting_value` varchar(500) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci NOT NULL DEFAULT '' COMMENT '设置Value',
  `remark` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '' COMMENT '备注',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_setting_key` (`setting_key`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_system_setting`
--

LOCK TABLES `t_system_setting` WRITE;
/*!40000 ALTER TABLE `t_system_setting` DISABLE KEYS */;
INSERT INTO `t_system_setting` VALUES (1,'WATERMARK_MOBILE_PDF_TEMPLATE','仅供演示｜${reportNo}｜${memberPhone}｜${now}','移动端报告 PDF 水印模板','2026-03-14 00:59:04');
/*!40000 ALTER TABLE `t_system_setting` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_user`
--

DROP TABLE IF EXISTS `t_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_user` (
  `id` int NOT NULL AUTO_INCREMENT,
  `birthday` date DEFAULT NULL,
  `gender` varchar(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `username` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `password` varchar(256) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `remark` varchar(32) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `station` varchar(1) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `telephone` varchar(11) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `username` (`username`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_user`
--

LOCK TABLES `t_user` WRITE;
/*!40000 ALTER TABLE `t_user` DISABLE KEYS */;
INSERT INTO `t_user` VALUES (1,'1999-07-16','0','admin','$2a$10$pdgih0MTe6nVfBMSIk6Sxe7nK/g5vMaZuy7oInaQUGqJ6EABNx8Zi',NULL,'1','18155719219'),(7,'2020-09-19','0','孙志伟','$2a$10$pdgih0MTe6nVfBMSIk6Sxe7nK/g5vMaZuy7oInaQUGqJ6EABNx8Zi','数据报表管理员','1','13833333333'),(8,'2020-09-12','0','李茂文','$2a$10$DJ8q9PSL7z7WdgWbILjsEenxYCSk4n0DhV6dO4m1a50AjVmZR625y','健康管理','0','13855555555'),(11,'2020-09-21','0','万家鑫','$2a$10$pdgih0MTe6nVfBMSIk6Sxe7nK/g5vMaZuy7oInaQUGqJ6EABNx8Zi','HR','0','12321414322'),(16,'2011-09-19','1','周宏斌','$2a$10$pdgih0MTe6nVfBMSIk6Sxe7nK/g5vMaZuy7oInaQUGqJ6EABNx8Zi','后台系统管理员','1','15855424029'),(17,'2022-06-14','1','yy','$2a$10$HRGwsNvEIaPhxX..hlO3S./Ysz5ziCmkipjYM78uUItzOQ1XoJAXm','yy','1','19980813463');
/*!40000 ALTER TABLE `t_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_user_institution`
--

DROP TABLE IF EXISTS `t_user_institution`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_user_institution` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL COMMENT '后台用户ID(t_user.id)',
  `address_id` int NOT NULL COMMENT '体检机构ID(t_address.id)',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_address` (`user_id`,`address_id`) USING BTREE,
  KEY `idx_user_institution_user` (`user_id`) USING BTREE,
  KEY `idx_user_institution_address` (`address_id`) USING BTREE,
  CONSTRAINT `fk_user_institution_address` FOREIGN KEY (`address_id`) REFERENCES `t_address` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_institution_user` FOREIGN KEY (`user_id`) REFERENCES `t_user` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_user_institution`
--

LOCK TABLES `t_user_institution` WRITE;
/*!40000 ALTER TABLE `t_user_institution` DISABLE KEYS */;
INSERT INTO `t_user_institution` VALUES (1,7,12,'2026-03-10 00:00:00'),(2,16,12,'2026-03-10 00:00:00'),(3,8,13,'2026-03-10 00:00:00'),(4,11,15,'2026-03-10 00:00:00');
/*!40000 ALTER TABLE `t_user_institution` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `t_user_role`
--

DROP TABLE IF EXISTS `t_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_user_role` (
  `user_id` int NOT NULL,
  `role_id` int NOT NULL,
  PRIMARY KEY (`user_id`,`role_id`) USING BTREE,
  KEY `FK_Reference_8` (`role_id`) USING BTREE,
  CONSTRAINT `t_user_role_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `t_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `t_user_role_ibfk_2` FOREIGN KEY (`role_id`) REFERENCES `t_role` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 ROW_FORMAT=COMPACT;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `t_user_role`
--

LOCK TABLES `t_user_role` WRITE;
/*!40000 ALTER TABLE `t_user_role` DISABLE KEYS */;
INSERT INTO `t_user_role` VALUES (1,1),(7,7),(8,7),(16,14),(7,17),(11,18),(8,19),(16,19),(7,20),(8,20),(11,20),(17,23);
/*!40000 ALTER TABLE `t_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'health_test'
--

--
-- Dumping routines for database 'health_test'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-03-16 11:30:16
