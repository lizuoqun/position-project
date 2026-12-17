-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: localhost    Database: position_platform
-- ------------------------------------------------------
-- Server version	8.0.46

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
-- Table structure for table `alert_record`
--

DROP TABLE IF EXISTS `alert_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `alert_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'å‘Šè­¦ID',
  `rule_id` bigint DEFAULT NULL COMMENT 'è§¦å‘çš„è§„åˆ™ID',
  `user_id` bigint NOT NULL COMMENT 'æ‰€å±žç”¨æˆ·ID',
  `device_id` bigint NOT NULL COMMENT 'è®¾å¤‡ID',
  `device_no` varchar(64) DEFAULT NULL COMMENT 'è®¾å¤‡ç¼–å·(å†—ä½™)',
  `alert_type` tinyint NOT NULL COMMENT 'å‘Šè­¦ç±»åž‹',
  `alert_content` varchar(255) DEFAULT NULL COMMENT 'å‘Šè­¦å†…å®¹',
  `lng` decimal(10,7) DEFAULT NULL COMMENT 'å‘Šè­¦æ—¶ç»åº¦',
  `lat` decimal(10,7) DEFAULT NULL COMMENT 'å‘Šè­¦æ—¶çº¬åº¦',
  `handle_status` tinyint NOT NULL DEFAULT '0' COMMENT 'å¤„ç†çŠ¶æ€: 0æœªå¤„ç† 1å·²å¤„ç† 2å·²å¿½ç•¥',
  `handle_user` bigint DEFAULT NULL COMMENT 'å¤„ç†äººID',
  `handle_time` datetime DEFAULT NULL COMMENT 'å¤„ç†æ—¶é—´',
  `alert_time` datetime NOT NULL COMMENT 'å‘Šè­¦å‘ç”Ÿæ—¶é—´',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_device` (`device_id`),
  KEY `idx_alert_time` (`alert_time`),
  KEY `idx_handle` (`handle_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='å‘Šè­¦è®°å½•è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `alert_record`
--

LOCK TABLES `alert_record` WRITE;
/*!40000 ALTER TABLE `alert_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `alert_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `alert_rule`
--

DROP TABLE IF EXISTS `alert_rule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `alert_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'è§„åˆ™ID',
  `user_id` bigint NOT NULL COMMENT 'æ‰€å±žç”¨æˆ·ID',
  `rule_name` varchar(128) NOT NULL COMMENT 'è§„åˆ™åç§°',
  `alert_type` tinyint NOT NULL COMMENT 'ç±»åž‹: 1ç¦»çº¿ 2è¶…é€Ÿ 3è¶Šç•Œ 4é™æ­¢è¶…æ—¶ 5ä½Žç”µé‡',
  `threshold` decimal(10,2) DEFAULT NULL COMMENT 'é˜ˆå€¼(é€Ÿåº¦km/hæˆ–ç”µé‡%)',
  `device_scope` tinyint NOT NULL DEFAULT '1' COMMENT 'èŒƒå›´: 1å…¨éƒ¨è®¾å¤‡ 2æŒ‡å®šè®¾å¤‡',
  `device_ids` text COMMENT 'æŒ‡å®šè®¾å¤‡IDåˆ—è¡¨JSON',
  `notice_way` varchar(64) DEFAULT NULL COMMENT 'é€šçŸ¥æ–¹å¼: station,sms,email',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1å¯ç”¨ 0åœç”¨',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='å‘Šè­¦è§„åˆ™è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `alert_rule`
--

LOCK TABLES `alert_rule` WRITE;
/*!40000 ALTER TABLE `alert_rule` DISABLE KEYS */;
/*!40000 ALTER TABLE `alert_rule` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `device`
--

DROP TABLE IF EXISTS `device`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'è®¾å¤‡ID',
  `device_no` varchar(64) NOT NULL COMMENT 'è®¾å¤‡ç¼–å·(ä¸šåŠ¡å”¯ä¸€æ ‡è¯†)',
  `device_name` varchar(128) DEFAULT NULL COMMENT 'è®¾å¤‡åç§°',
  `imei` varchar(32) DEFAULT NULL COMMENT 'IMEI',
  `model` varchar(64) DEFAULT NULL COMMENT 'è®¾å¤‡åž‹å·',
  `sim_no` varchar(32) DEFAULT NULL COMMENT 'SIMå¡å·',
  `firmware_version` varchar(32) DEFAULT NULL COMMENT 'å›ºä»¶ç‰ˆæœ¬',
  `mqtt_token` varchar(255) DEFAULT NULL COMMENT 'MQTTä¸ŠæŠ¥é‰´æƒToken',
  `owner_id` bigint DEFAULT NULL COMMENT 'æ‰€å±žç”¨æˆ·ID',
  `group_id` bigint DEFAULT NULL COMMENT 'åˆ†ç»„ID',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT 'çŠ¶æ€: 0ç¦»çº¿ 1åœ¨çº¿ 2æ•…éšœ 3åœç”¨',
  `last_lng` decimal(10,7) DEFAULT NULL COMMENT 'æœ€åŽç»åº¦(WGS84), Rediså¿«ç…§',
  `last_lat` decimal(10,7) DEFAULT NULL COMMENT 'æœ€åŽçº¬åº¦(WGS84), Rediså¿«ç…§',
  `last_report_time` datetime DEFAULT NULL COMMENT 'æœ€åŽä¸ŠæŠ¥æ—¶é—´',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT 'é€»è¾‘åˆ é™¤: 0å¦ 1æ˜¯',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_no` (`device_no`),
  KEY `idx_owner` (`owner_id`),
  KEY `idx_group` (`group_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='è®¾å¤‡ä¸»è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `device`
--

LOCK TABLES `device` WRITE;
/*!40000 ALTER TABLE `device` DISABLE KEYS */;
/*!40000 ALTER TABLE `device` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `device_group`
--

DROP TABLE IF EXISTS `device_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `device_group` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'åˆ†ç»„ID',
  `group_name` varchar(128) NOT NULL COMMENT 'åˆ†ç»„åç§°',
  `owner_id` bigint DEFAULT NULL COMMENT 'æ‰€å±žç”¨æˆ·ID',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT 'çˆ¶åˆ†ç»„ID, 0ä¸ºé¡¶çº§',
  `sort` int DEFAULT '0' COMMENT 'æŽ’åº',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_owner` (`owner_id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='è®¾å¤‡åˆ†ç»„è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `device_group`
--

LOCK TABLES `device_group` WRITE;
/*!40000 ALTER TABLE `device_group` DISABLE KEYS */;
/*!40000 ALTER TABLE `device_group` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `geofence`
--

DROP TABLE IF EXISTS `geofence`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `geofence` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'å›´æ ID',
  `fence_name` varchar(128) NOT NULL COMMENT 'å›´æ åç§°',
  `user_id` bigint NOT NULL COMMENT 'æ‰€å±žç”¨æˆ·ID',
  `fence_type` tinyint NOT NULL COMMENT 'ç±»åž‹: 1åœ†å½¢ 2å¤šè¾¹å½¢',
  `center_lng` decimal(10,7) DEFAULT NULL COMMENT 'åœ†å¿ƒç»åº¦(åœ†å½¢)',
  `center_lat` decimal(10,7) DEFAULT NULL COMMENT 'åœ†å¿ƒçº¬åº¦(åœ†å½¢)',
  `radius` int DEFAULT NULL COMMENT 'åŠå¾„(ç±³, åœ†å½¢)',
  `points` text COMMENT 'é¡¶ç‚¹åæ ‡JSONæ•°ç»„(å¤šè¾¹å½¢)',
  `alert_type` tinyint DEFAULT '3' COMMENT 'å‘Šè­¦: 1è¿›å…¥ 2ç¦»å¼€ 3è¿›å‡ºéƒ½å‘Šè­¦',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1å¯ç”¨ 0åœç”¨',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ç”µå­å›´æ è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `geofence`
--

LOCK TABLES `geofence` WRITE;
/*!40000 ALTER TABLE `geofence` DISABLE KEYS */;
/*!40000 ALTER TABLE `geofence` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_data`
--

DROP TABLE IF EXISTS `sys_dict_data`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_data` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'å­—å…¸æ•°æ®ID',
  `dict_type` varchar(128) NOT NULL COMMENT 'å­—å…¸ç±»åž‹(å…³è” sys_dict_type.dict_type)',
  `dict_value` varchar(64) NOT NULL COMMENT 'å­—å…¸å€¼(å³é­”æ³•å€¼, å¦‚ 1)',
  `dict_label` varchar(128) NOT NULL COMMENT 'æ˜¾ç¤ºæ–‡æœ¬(ä¸­æ–‡, å¦‚ åœ¨çº¿)',
  `dict_sort` int DEFAULT '0' COMMENT 'æ˜¾ç¤ºæŽ’åº',
  `css_class` varchar(64) DEFAULT NULL COMMENT 'æ ·å¼ç±»(å¦‚ success/danger/warning, å‰ç«¯æ ‡ç­¾ç€è‰²)',
  `is_default` tinyint DEFAULT '0' COMMENT 'æ˜¯å¦é»˜è®¤: 1æ˜¯ 0å¦',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1æ­£å¸¸ 0åœç”¨',
  `remark` varchar(255) DEFAULT NULL COMMENT 'å¤‡æ³¨',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_value` (`dict_type`,`dict_value`),
  KEY `idx_type` (`dict_type`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='å­—å…¸æ•°æ®è¡¨(é­”æ³•å€¼-ä¸­æ–‡æ˜ å°„)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_data`
--

LOCK TABLES `sys_dict_data` WRITE;
/*!40000 ALTER TABLE `sys_dict_data` DISABLE KEYS */;
INSERT INTO `sys_dict_data` VALUES (1,'device_status','0','ç¦»çº¿',1,'info',1,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(2,'device_status','1','åœ¨çº¿',2,'success',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(3,'device_status','2','æ•…éšœ',3,'danger',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(4,'device_status','3','åœç”¨',4,'warning',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(5,'user_status','0','ç¦ç”¨',1,'danger',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(6,'user_status','1','æ­£å¸¸',2,'success',1,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(7,'alert_type','1','è®¾å¤‡ç¦»çº¿',1,'info',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(8,'alert_type','2','è¶…é€Ÿ',2,'warning',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(9,'alert_type','3','è¶Šç•Œ',3,'danger',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(10,'alert_type','4','é™æ­¢è¶…æ—¶',4,'warning',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(11,'alert_type','5','ä½Žç”µé‡',5,'warning',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(12,'fence_type','1','åœ†å½¢',1,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(13,'fence_type','2','å¤šè¾¹å½¢',2,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(14,'alert_handle','0','æœªå¤„ç†',1,'danger',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(15,'alert_handle','1','å·²å¤„ç†',2,'success',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(16,'alert_handle','2','å·²å¿½ç•¥',3,'info',0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(17,'user_device_rel','1','æ‰€æœ‰è€…',1,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(18,'user_device_rel','2','è¢«æŽˆæƒæŸ¥çœ‹',2,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(19,'login_event','1','ç™»å½•',1,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(20,'login_event','2','ç™»å‡º',2,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(21,'login_event','3','è¢«é¡¶ä¸‹çº¿',3,NULL,0,1,NULL,'2026-12-17 11:18:59','2026-12-17 11:18:59');
/*!40000 ALTER TABLE `sys_dict_data` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_type`
--

DROP TABLE IF EXISTS `sys_dict_type`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_type` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'å­—å…¸ç±»åž‹ID',
  `dict_name` varchar(128) NOT NULL COMMENT 'å­—å…¸åç§°(å¦‚: è®¾å¤‡çŠ¶æ€)',
  `dict_type` varchar(128) NOT NULL COMMENT 'å­—å…¸ç±»åž‹æ ‡è¯†(å¦‚: device_status)',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1æ­£å¸¸ 0åœç”¨',
  `remark` varchar(255) DEFAULT NULL COMMENT 'å¤‡æ³¨',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_type` (`dict_type`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='å­—å…¸ç±»åž‹è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_type`
--

LOCK TABLES `sys_dict_type` WRITE;
/*!40000 ALTER TABLE `sys_dict_type` DISABLE KEYS */;
INSERT INTO `sys_dict_type` VALUES (1,'è®¾å¤‡çŠ¶æ€','device_status',1,'device.status çŠ¶æ€å›žæ˜¾','2026-12-17 11:18:59','2026-12-17 11:18:59'),(2,'ç”¨æˆ·çŠ¶æ€','user_status',1,'sys_user.status','2026-12-17 11:18:59','2026-12-17 11:18:59'),(3,'å‘Šè­¦ç±»åž‹','alert_type',1,'alert_rule/alert_record.alert_type','2026-12-17 11:18:59','2026-12-17 11:18:59'),(4,'å›´æ ç±»åž‹','fence_type',1,'geofence.fence_type','2026-12-17 11:18:59','2026-12-17 11:18:59'),(5,'å‘Šè­¦å¤„ç†çŠ¶æ€','alert_handle',1,'alert_record.handle_status','2026-12-17 11:18:59','2026-12-17 11:18:59'),(6,'ç”¨æˆ·è®¾å¤‡å…³ç³»','user_device_rel',1,'user_device.relation_type','2026-12-17 11:18:59','2026-12-17 11:18:59'),(7,'æ—¥å¿—äº‹ä»¶ç±»åž‹','login_event',1,'sys_login_log.event_type','2026-12-17 11:18:59','2026-12-17 11:18:59');
/*!40000 ALTER TABLE `sys_dict_type` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_file`
--

DROP TABLE IF EXISTS `sys_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'æ–‡ä»¶ID',
  `file_name` varchar(255) NOT NULL COMMENT 'åŽŸå§‹æ–‡ä»¶å',
  `object_name` varchar(512) NOT NULL COMMENT 'MinIOå¯¹è±¡å(å«è·¯å¾„, å¦‚ avatar/2026/12/xxx.png)',
  `bucket` varchar(64) NOT NULL COMMENT 'å­˜å‚¨æ¡¶å',
  `file_url` varchar(512) DEFAULT NULL COMMENT 'è®¿é—®URL(å…¬å¼€è¯»)æˆ–å¯¹è±¡é”®',
  `file_size` bigint DEFAULT NULL COMMENT 'æ–‡ä»¶å¤§å°(å­—èŠ‚)',
  `content_type` varchar(128) DEFAULT NULL COMMENT 'MIMEç±»åž‹(å¦‚ image/png)',
  `biz_type` varchar(64) DEFAULT NULL COMMENT 'ä¸šåŠ¡ç±»åž‹: avatar/device_image/attachment',
  `biz_id` bigint DEFAULT NULL COMMENT 'å…³è”ä¸šåŠ¡ID(å¦‚ç”¨æˆ·ID)',
  `upload_user` bigint DEFAULT NULL COMMENT 'ä¸Šä¼ ç”¨æˆ·ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_object` (`object_name`),
  KEY `idx_biz` (`biz_type`,`biz_id`),
  KEY `idx_upload_user` (`upload_user`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æ–‡ä»¶å­˜å‚¨å…ƒæ•°æ®è¡¨(MinIO)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_file`
--

LOCK TABLES `sys_file` WRITE;
/*!40000 ALTER TABLE `sys_file` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_file` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_login_log`
--

DROP TABLE IF EXISTS `sys_login_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL COMMENT 'ç”¨æˆ·ID',
  `username` varchar(64) DEFAULT NULL COMMENT 'ç™»å½•è´¦å·',
  `ip` varchar(64) DEFAULT NULL COMMENT 'IPåœ°å€',
  `user_agent` varchar(255) DEFAULT NULL COMMENT 'User-Agent',
  `event_type` tinyint NOT NULL DEFAULT '1' COMMENT 'äº‹ä»¶: 1ç™»å½• 2ç™»å‡º 3è¢«é¡¶ä¸‹çº¿',
  `status` tinyint DEFAULT NULL COMMENT 'ç»“æžœ: 1æˆåŠŸ 0å¤±è´¥',
  `msg` varchar(255) DEFAULT NULL COMMENT 'æç¤ºä¿¡æ¯/è¢«è¸¢åŽŸå› ',
  `login_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'äº‹ä»¶æ—¶é—´',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_time` (`login_time`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ç™»å½•æ—¥å¿—è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_login_log`
--

LOCK TABLES `sys_login_log` WRITE;
/*!40000 ALTER TABLE `sys_login_log` DISABLE KEYS */;
INSERT INTO `sys_login_log` VALUES (1,1,'admin','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36',1,1,'登录成功','2026-12-17 11:19:27');
/*!40000 ALTER TABLE `sys_login_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_oper_log`
--

DROP TABLE IF EXISTS `sys_oper_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_oper_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `module` varchar(64) DEFAULT NULL COMMENT 'æ“ä½œæ¨¡å—',
  `type` varchar(32) DEFAULT NULL COMMENT 'æ“ä½œç±»åž‹(å¢žåˆ æ”¹æŸ¥/å¯¼å‡º)',
  `description` varchar(255) DEFAULT NULL COMMENT 'æ“ä½œæè¿°',
  `method` varchar(255) DEFAULT NULL COMMENT 'è¯·æ±‚æ–¹æ³•',
  `request_url` varchar(512) DEFAULT NULL COMMENT 'è¯·æ±‚URL',
  `user_id` bigint DEFAULT NULL COMMENT 'æ“ä½œäººID',
  `username` varchar(64) DEFAULT NULL COMMENT 'æ“ä½œäººè´¦å·',
  `ip` varchar(64) DEFAULT NULL COMMENT 'æ“ä½œIP',
  `user_agent` varchar(255) DEFAULT NULL COMMENT 'User-Agent',
  `request_param` text COMMENT 'è¯·æ±‚å‚æ•°(æ•æ„Ÿå­—æ®µå·²è„±æ•)',
  `status` tinyint DEFAULT NULL COMMENT 'ç»“æžœ: 1æˆåŠŸ 0å¤±è´¥',
  `error_msg` text COMMENT 'é”™è¯¯ä¿¡æ¯',
  `cost_ms` int DEFAULT NULL COMMENT 'è€—æ—¶(æ¯«ç§’)',
  `oper_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'æ“ä½œæ—¶é—´',
  PRIMARY KEY (`id`),
  KEY `idx_oper_time` (`oper_time`),
  KEY `idx_user` (`user_id`),
  KEY `idx_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æ“ä½œæ—¥å¿—è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_oper_log`
--

LOCK TABLES `sys_oper_log` WRITE;
/*!40000 ALTER TABLE `sys_oper_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `sys_oper_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_permission`
--

DROP TABLE IF EXISTS `sys_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'æƒé™ID',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT 'çˆ¶çº§ID, 0ä¸ºé¡¶çº§',
  `perm_name` varchar(64) NOT NULL COMMENT 'æƒé™åç§°',
  `perm_type` tinyint NOT NULL COMMENT 'ç±»åž‹: 1ç›®å½• 2èœå• 3æŒ‰é’®',
  `perm_code` varchar(128) DEFAULT NULL COMMENT 'æƒé™æ ‡è¯†(å¦‚ device:add)',
  `path` varchar(255) DEFAULT NULL COMMENT 'å‰ç«¯è·¯ç”±è·¯å¾„',
  `component` varchar(255) DEFAULT NULL COMMENT 'å‰ç«¯ç»„ä»¶è·¯å¾„',
  `icon` varchar(64) DEFAULT NULL COMMENT 'èœå•å›¾æ ‡',
  `sort` int DEFAULT '0' COMMENT 'æŽ’åº',
  `visible` tinyint DEFAULT '1' COMMENT 'æ˜¯å¦æ˜¾ç¤º: 1æ˜¯ 0å¦',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1æ­£å¸¸ 0ç¦ç”¨',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='æƒé™è¡¨(èœå•/æŒ‰é’®)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_permission`
--

LOCK TABLES `sys_permission` WRITE;
/*!40000 ALTER TABLE `sys_permission` DISABLE KEYS */;
INSERT INTO `sys_permission` VALUES (1,0,'å®žæ—¶ç›‘æŽ§',1,NULL,'/monitor',NULL,'location',1,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(2,0,'è®¾å¤‡ç®¡ç†',1,NULL,'/device',NULL,'device',2,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(3,2,'è®¾å¤‡åˆ—è¡¨',2,'device:list','/device/list',NULL,NULL,1,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(4,2,'æ–°å¢žè®¾å¤‡',3,'device:add',NULL,NULL,NULL,2,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(5,2,'ç¼–è¾‘è®¾å¤‡',3,'device:edit',NULL,NULL,NULL,3,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(6,2,'åˆ é™¤è®¾å¤‡',3,'device:del',NULL,NULL,NULL,4,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(7,0,'è½¨è¿¹æŸ¥è¯¢',1,NULL,'/track',NULL,'route',3,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(8,0,'ç³»ç»Ÿç®¡ç†',1,NULL,'/system',NULL,'setting',4,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(9,8,'ç”¨æˆ·ç®¡ç†',2,'sys:user','/system/user',NULL,NULL,1,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(10,8,'è§’è‰²ç®¡ç†',2,'sys:role','/system/role',NULL,NULL,2,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59'),(11,8,'æ“ä½œæ—¥å¿—',2,'sys:operlog','/system/operlog',NULL,NULL,3,1,1,'2026-12-17 11:18:59','2026-12-17 11:18:59');
/*!40000 ALTER TABLE `sys_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'è§’è‰²ID',
  `role_name` varchar(64) NOT NULL COMMENT 'è§’è‰²åç§°',
  `role_code` varchar(64) NOT NULL COMMENT 'è§’è‰²æ ‡è¯†(å¦‚ ADMIN)',
  `sort` int DEFAULT '0' COMMENT 'æ˜¾ç¤ºæŽ’åº',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1æ­£å¸¸ 0ç¦ç”¨',
  `remark` varchar(255) DEFAULT NULL COMMENT 'å¤‡æ³¨',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='è§’è‰²è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` VALUES (1,'è¶…çº§ç®¡ç†å‘˜','SUPER_ADMIN',1,1,'å…¨éƒ¨æƒé™, å¯æŸ¥çœ‹æ‰€æœ‰è®¾å¤‡','2026-12-17 11:18:59','2026-12-17 11:18:59'),(2,'æ™®é€šç”¨æˆ·','USER',2,1,'ä»…å¯æŸ¥çœ‹/æ“ä½œè‡ªå·±ç»‘å®šçš„è®¾å¤‡','2026-12-17 11:18:59','2026-12-17 11:18:59');
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_permission`
--

DROP TABLE IF EXISTS `sys_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_id` bigint NOT NULL COMMENT 'è§’è‰²ID',
  `permission_id` bigint NOT NULL COMMENT 'æƒé™ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`,`permission_id`),
  KEY `idx_permission` (`permission_id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='è§’è‰²-æƒé™å…³è”è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_permission`
--

LOCK TABLES `sys_role_permission` WRITE;
/*!40000 ALTER TABLE `sys_role_permission` DISABLE KEYS */;
INSERT INTO `sys_role_permission` VALUES (1,1,1),(2,1,2),(5,1,3),(6,1,4),(7,1,5),(8,1,6),(3,1,7),(4,1,8),(9,1,9),(10,1,10),(11,1,11);
/*!40000 ALTER TABLE `sys_role_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ç”¨æˆ·ID',
  `username` varchar(64) NOT NULL COMMENT 'ç™»å½•è´¦å·',
  `password_hash` varchar(128) NOT NULL COMMENT 'å¯†ç å“ˆå¸Œ(BCrypt)',
  `nickname` varchar(64) DEFAULT NULL COMMENT 'æ˜µç§°',
  `phone` varchar(20) DEFAULT NULL COMMENT 'æ‰‹æœºå·',
  `email` varchar(128) DEFAULT NULL COMMENT 'é‚®ç®±',
  `avatar` varchar(255) DEFAULT NULL COMMENT 'å¤´åƒURL',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT 'çŠ¶æ€: 1æ­£å¸¸ 0ç¦ç”¨',
  `session_version` int NOT NULL DEFAULT '0' COMMENT 'ä¼šè¯ç‰ˆæœ¬å·, ç™»å½•æ—¶+1, ç”¨äºŽå•ç‚¹ç™»å½•è¸¢ä¸‹çº¿',
  `last_login_ip` varchar(64) DEFAULT NULL COMMENT 'æœ€åŽç™»å½•IP',
  `last_login_time` datetime DEFAULT NULL COMMENT 'æœ€åŽç™»å½•æ—¶é—´',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT 'é€»è¾‘åˆ é™¤: 0å¦ 1æ˜¯',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'åˆ›å»ºæ—¶é—´',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'æ›´æ–°æ—¶é—´',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ç³»ç»Ÿç”¨æˆ·è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'admin','$2a$10$adPMQ/5kEd/WOA/FMHmRTeMY5CUv5Qbw.eMrAaJfkx0498yBVa/zi','超级管理员',NULL,NULL,NULL,1,1,'0:0:0:0:0:0:0:1','2026-12-17 11:19:27',0,'2026-12-17 11:18:59','2026-12-17 11:26:45');
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT 'ç”¨æˆ·ID',
  `role_id` bigint NOT NULL COMMENT 'è§’è‰²ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_role` (`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ç”¨æˆ·-è§’è‰²å…³è”è¡¨';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_role`
--

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` VALUES (1,1,1);
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_device`
--

DROP TABLE IF EXISTS `user_device`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_device` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT 'ç”¨æˆ·ID',
  `device_id` bigint NOT NULL COMMENT 'è®¾å¤‡ID',
  `relation_type` tinyint NOT NULL DEFAULT '1' COMMENT 'å…³ç³»: 1æ‹¥æœ‰ 2è¢«æŽˆæƒæŸ¥çœ‹',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_device` (`user_id`,`device_id`),
  KEY `idx_device` (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ç”¨æˆ·-è®¾å¤‡ç»‘å®šè¡¨(æ•°æ®æƒé™)';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_device`
--

LOCK TABLES `user_device` WRITE;
/*!40000 ALTER TABLE `user_device` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_device` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-17 15:48:40
