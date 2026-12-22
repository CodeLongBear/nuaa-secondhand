-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: campus_secondhand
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
-- Current Database: `campus_secondhand`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `campus_secondhand` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `campus_secondhand`;

--
-- Table structure for table `tb_comment`
--

DROP TABLE IF EXISTS `tb_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `goods_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `parent_id` bigint DEFAULT '0',
  `content` varchar(500) NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_favorite`
--

DROP TABLE IF EXISTS `tb_favorite`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `goods_id` bigint NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_goods` (`user_id`,`goods_id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_follow`
--

DROP TABLE IF EXISTS `tb_follow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_follow` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '关注者id',
  `follow_user_id` bigint NOT NULL COMMENT '被关注者id',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_follow` (`user_id`,`follow_user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='关注表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_goods`
--

DROP TABLE IF EXISTS `tb_goods`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_goods` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) NOT NULL COMMENT '标题',
  `description` text COMMENT '描述',
  `category` varchar(50) DEFAULT NULL COMMENT '分类',
  `price` decimal(10,2) NOT NULL COMMENT '价格',
  `images` varchar(1000) DEFAULT NULL COMMENT '图片URL逗号分隔',
  `status` tinyint DEFAULT '1' COMMENT '状态 1在售 2已售 3下架',
  `seller_id` bigint NOT NULL COMMENT '卖家id',
  `longitude` double DEFAULT NULL COMMENT '经度',
  `latitude` double DEFAULT NULL COMMENT '纬度',
  `location` varchar(100) DEFAULT NULL COMMENT '位置描述',
  `condition_desc` varchar(200) DEFAULT NULL COMMENT '成色描述',
  `view_count` int DEFAULT '0' COMMENT '浏览量',
  `stock` int DEFAULT '1' COMMENT '库存',
  `is_hot` tinyint DEFAULT '0' COMMENT '是否热门抢购 0否1是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_seller` (`seller_id`),
  KEY `idx_category` (`category`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_message`
--

DROP TABLE IF EXISTS `tb_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_message` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `from_user_id` bigint NOT NULL,
  `to_user_id` bigint NOT NULL,
  `type` tinyint NOT NULL,
  `content` varchar(500) DEFAULT NULL,
  `goods_id` bigint DEFAULT NULL,
  `is_read` tinyint DEFAULT '0',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_to_user` (`to_user_id`,`is_read`)
) ENGINE=InnoDB AUTO_INCREMENT=38 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_order`
--

DROP TABLE IF EXISTS `tb_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(40) NOT NULL COMMENT '订单号',
  `goods_id` bigint NOT NULL COMMENT '商品id',
  `buyer_id` bigint NOT NULL COMMENT '买家id',
  `seller_id` bigint NOT NULL COMMENT '卖家id',
  `price` decimal(10,2) NOT NULL COMMENT '成交价',
  `status` tinyint DEFAULT '1' COMMENT '状态 1已拍 2面交中 3已完成 4已取消',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_buyer` (`buyer_id`),
  KEY `idx_seller` (`seller_id`)
) ENGINE=InnoDB AUTO_INCREMENT=42 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_review`
--

DROP TABLE IF EXISTS `tb_review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_review` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `reviewer_id` bigint NOT NULL,
  `target_user_id` bigint NOT NULL,
  `score` tinyint NOT NULL,
  `content` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_reviewer` (`order_id`,`reviewer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `tb_user`
--

DROP TABLE IF EXISTS `tb_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tb_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `student_no` varchar(20) NOT NULL COMMENT '学号（登录账号）',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `password` varchar(100) DEFAULT NULL COMMENT '密码',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `school` varchar(100) DEFAULT NULL COMMENT '学院',
  `credit` int DEFAULT '0' COMMENT '积分',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint DEFAULT '0' COMMENT '逻辑删除 0否1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_no` (`student_no`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-22 15:07:31
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: campus_secondhand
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
-- Dumping data for table `tb_goods`
--

LOCK TABLES `tb_goods` WRITE;
/*!40000 ALTER TABLE `tb_goods` DISABLE KEYS */;
INSERT INTO `tb_goods` (`id`, `title`, `description`, `category`, `price`, `images`, `status`, `seller_id`, `longitude`, `latitude`, `location`, `condition_desc`, `view_count`, `stock`, `is_hot`, `create_time`, `update_time`, `deleted`) VALUES (1,'高等数学教材','同济版高数第七版，九成新，无笔记','书籍',15.00,'/uploads/photo01.jpg',2,1,118.79,31.9388,'将军路校区','九成新',0,0,0,'2026-11-10 23:01:36','2026-12-22 12:44:49',0),(2,'iPad 2021','iPad 9代 64G WiFi，功能正常，送保护壳','数码',1800.00,'/uploads/photo02.jpg',1,1,118.79,31.9388,'将军路校区','九成新',0,1,0,'2026-11-10 23:01:36','2026-11-11 22:18:53',0),(3,'通勤自行车','通勤自行车，车况良好，可试骑','生活用品',200.00,'/uploads/photo03.jpg',1,1,118.79,31.9388,'将军路校区','八成新',0,1,0,'2026-11-10 23:01:36','2026-11-11 22:18:53',0),(4,'机械键盘','Cherry 红轴机械键盘，按键灵敏','数码',150.00,'/uploads/photo04.jpg',1,1,118.79,31.9388,'将军路校区','九成新',0,5,1,'2026-11-10 23:01:36','2026-11-12 21:27:29',0),(5,'山地自行车','捷安特山地车，变速顺畅，骑行轻松','运动',380.00,'/uploads/photo05.jpg',1,1,118.793,31.939,'将军路校区','八成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(6,'考研英语真题集','近十年真题汇编，含详解，少量标注','书籍',20.00,'/uploads/photo06.jpg',1,1,118.793,31.939,'将军路校区','七成新及以下',0,1,0,'2026-11-11 17:12:22','2026-11-12 20:45:42',0),(7,'头戴式电竞耳机','7.1 声道电竞耳机，带麦克风，音质好','数码',120.00,'/uploads/photo07.jpg',1,1,118.793,31.939,'将军路校区','九成新',0,3,1,'2026-11-11 17:12:22','2026-12-22 11:12:56',0),(8,'护眼台灯','三档调光护眼台灯，宿舍学习必备','生活用品',30.00,'/uploads/photo08.jpg',1,1,118.793,31.939,'将军路校区','九成新',0,4,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(10,'数位板','手绘数位板，绘画设计专用，附压感笔','数码',260.00,'/uploads/photo10.jpg',1,1,118.807,32.038,'明故宫校区','九成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(11,'考研政治资料','肖秀荣全套+徐涛网课笔记，重点已划','书籍',25.00,'/uploads/photo11.jpg',1,1,118.807,32.038,'明故宫校区','七成新及以下',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(12,'加湿器','静音加湿器，秋冬宿舍防干燥','生活用品',40.00,'/uploads/photo12.jpg',1,1,118.807,32.038,'明故宫校区','九成新',0,3,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(13,'冬季棉服','加厚棉服，保暖效果好，尺码 L','服饰',90.00,'/uploads/photo13.jpg',1,1,118.807,32.038,'明故宫校区','八成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(14,'民谣吉他','41寸民谣吉他，音色不错，送琴包','其他',300.00,'/uploads/photo14.jpg',1,1,118.807,32.038,'明故宫校区','八成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(15,'平板电脑支架','铝合金折叠支架，追剧上网课两用','数码',25.00,'/uploads/photo15.jpg',1,1,119.47,31.42,'天目湖校区','全新',0,5,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(16,'高等数学习题集','同济配套习题集，含答案解析','书籍',15.00,'/uploads/photo16.jpg',1,1,119.47,31.42,'天目湖校区','八成新',0,2,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(17,'羽毛球拍一对','碳素球拍一对，轻便耐用，送球','运动',60.00,'/uploads/photo17.jpg',1,1,119.47,31.42,'天目湖校区','九成新',0,2,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(18,'全新帆布鞋','全新帆布鞋 42 码，未拆吊牌','服饰',70.00,'/uploads/photo18.jpg',1,1,119.47,31.42,'天目湖校区','全新',0,3,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(19,'宿舍床上桌','折叠床上小桌，稳固，学习追剧方便','生活用品',35.00,'/uploads/photo19.jpg',1,1,119.47,31.42,'天目湖校区','九成新',0,4,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),(20,'蓝牙小音箱','便携蓝牙音箱，续航长，低音足','数码',150.00,'/uploads/photo20.jpg',1,1,119.47,31.42,'天目湖校区','九成新',0,3,1,'2026-11-11 17:12:22','2026-11-12 21:27:29',0),(21,'斯伯丁篮球','正品斯伯丁，室内外通用，手感好','运动',45.00,'/uploads/photo09.jpg',1,1,118.793,31.939,'将军路校区','八成新',0,2,1,'2026-11-12 21:24:04','2026-11-12 21:27:29',0);
/*!40000 ALTER TABLE `tb_goods` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-22 15:07:32
-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: campus_secondhand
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
-- Dumping data for table `tb_user`
--
-- WHERE:  student_no='20210001'

LOCK TABLES `tb_user` WRITE;
/*!40000 ALTER TABLE `tb_user` DISABLE KEYS */;
INSERT INTO `tb_user` (`id`, `student_no`, `nickname`, `password`, `phone`, `avatar`, `school`, `credit`, `create_time`, `update_time`, `deleted`) VALUES (1,'20210001','测试同学',NULL,NULL,NULL,'计算机学院',0,'2026-11-10 23:01:36','2026-11-10 23:01:36',0);
/*!40000 ALTER TABLE `tb_user` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-22 15:07:32
