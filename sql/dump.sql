-- MySQL dump 10.13  Distrib 8.4.11, for Linux (x86_64)
--
-- Host: 127.0.0.1    Database: cs410-project
-- ------------------------------------------------------
-- Server version	8.4.11-0ubuntu0.26.04.1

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
-- Current Database: `cs410-project`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `cs410-project` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `cs410-project`;

--
-- Table structure for table `Assignment`
--

DROP TABLE IF EXISTS `Assignment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `Assignment` (
  `courseNum` varchar(10) NOT NULL,
  `term` varchar(8) NOT NULL,
  `sectionNum` varchar(8) NOT NULL,
  `categoryName` varchar(50) NOT NULL,
  `name` varchar(100) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `pointVal` decimal(6,2) NOT NULL,
  PRIMARY KEY (`courseNum`,`term`,`sectionNum`,`categoryName`,`name`),
  UNIQUE KEY `UQ_Assignment_Name` (`courseNum`,`term`,`sectionNum`,`name`),
  CONSTRAINT `FK_Assignment_Categories` FOREIGN KEY (`courseNum`, `term`, `sectionNum`, `categoryName`) REFERENCES `Categories` (`courseNum`, `term`, `sectionNum`, `name`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `CK_Assignment_Points` CHECK ((`pointVal` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `Assignment`
--

LOCK TABLES `Assignment` WRITE;
/*!40000 ALTER TABLE `Assignment` DISABLE KEYS */;
INSERT INTO `Assignment` VALUES ('CS253','Sp26','1','exams','Exam1','Exam 1',100.00),('CS253','Sp26','1','labs','Lab1','Shell basics',10.00),('CS253','Sp26','1','labs','Lab2','Pointers',10.00),('CS321','Fa26','1','sprints','Sprint1','Sprint 1 demo',100.00),('CS410','Fa26','1','exam','Final','Final exam',150.00),('CS410','Fa26','1','exam','Midterm','Midterm exam',100.00),('CS410','Fa26','1','homework','HW1','ER diagrams',100.00),('CS410','Fa26','1','homework','HW2','Relational mapping',100.00),('CS410','Fa26','1','homework','HW3','SQL queries',100.00),('CS410','Fa26','1','homework','HW4','Normalization',100.00),('CS410','Fa26','1','project','Checkpoint','Working checkpoint',30.00),('CS410','Fa26','1','project','FinalProject','Final project submission',100.00),('CS410','Fa26','1','project','Proposal','Project proposal and schema',20.00),('CS410','Fa26','2','exam','Midterm','Midterm exam',100.00),('CS410','Fa26','2','homework','HW1','Homework 1',100.00),('CS410','Fa26','2','homework','HW2','Homework 2',100.00),('CS410','Fa26','2','project','Project','Course project',100.00),('CS410','Sp26','1','exam','Final','Final',100.00),('CS410','Sp26','1','exam','Midterm','Midterm',100.00),('CS410','Sp26','1','homework','HW1','SQL basics',50.00),('CS410','Sp26','1','homework','HW2','Joins',50.00),('CS410','Sp26','1','project','Project','Project',100.00);
/*!40000 ALTER TABLE `Assignment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `Categories`
--

DROP TABLE IF EXISTS `Categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `Categories` (
  `courseNum` varchar(10) NOT NULL,
  `term` varchar(8) NOT NULL,
  `sectionNum` varchar(8) NOT NULL,
  `name` varchar(50) NOT NULL,
  `weight` decimal(5,2) NOT NULL,
  PRIMARY KEY (`courseNum`,`term`,`sectionNum`,`name`),
  CONSTRAINT `FK_Categories_Class` FOREIGN KEY (`courseNum`, `term`, `sectionNum`) REFERENCES `Class` (`courseNum`, `term`, `sectionNum`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `CK_Categories_Weight` CHECK ((`weight` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `Categories`
--

LOCK TABLES `Categories` WRITE;
/*!40000 ALTER TABLE `Categories` DISABLE KEYS */;
INSERT INTO `Categories` VALUES ('CS253','Sp26','1','exams',50.00),('CS253','Sp26','1','labs',50.00),('CS321','Fa26','1','final',40.00),('CS321','Fa26','1','sprints',60.00),('CS410','Fa26','1','exam',40.00),('CS410','Fa26','1','homework',40.00),('CS410','Fa26','1','participation',10.00),('CS410','Fa26','1','project',30.00),('CS410','Fa26','2','exam',40.00),('CS410','Fa26','2','homework',40.00),('CS410','Fa26','2','project',30.00),('CS410','Sp26','1','exam',50.00),('CS410','Sp26','1','homework',30.00),('CS410','Sp26','1','project',20.00);
/*!40000 ALTER TABLE `Categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `Class`
--

DROP TABLE IF EXISTS `Class`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `Class` (
  `courseNum` varchar(10) NOT NULL,
  `term` varchar(8) NOT NULL,
  `sectionNum` varchar(8) NOT NULL,
  `description` varchar(100) DEFAULT NULL,
  PRIMARY KEY (`courseNum`,`term`,`sectionNum`),
  KEY `idx_class_term_course` (`term`,`courseNum`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `Class`
--

LOCK TABLES `Class` WRITE;
/*!40000 ALTER TABLE `Class` DISABLE KEYS */;
INSERT INTO `Class` VALUES ('CS253','Sp26','1','Systems Programming'),('CS321','Fa26','1','Software Engineering'),('CS410','Fa26','1','Databases'),('CS410','Fa26','2','Databases'),('CS410','Sp26','1','Databases');
/*!40000 ALTER TABLE `Class` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `Enrollments`
--

DROP TABLE IF EXISTS `Enrollments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `Enrollments` (
  `studentId` int NOT NULL,
  `courseNum` varchar(10) NOT NULL,
  `term` varchar(8) NOT NULL,
  `sectionNum` varchar(8) NOT NULL,
  PRIMARY KEY (`studentId`,`courseNum`,`term`,`sectionNum`),
  KEY `FK_Enrollments_Class` (`courseNum`,`term`,`sectionNum`),
  CONSTRAINT `FK_Enrollments_Class` FOREIGN KEY (`courseNum`, `term`, `sectionNum`) REFERENCES `Class` (`courseNum`, `term`, `sectionNum`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `FK_Enrollments_Student` FOREIGN KEY (`studentId`) REFERENCES `Student` (`studentId`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `Enrollments`
--

LOCK TABLES `Enrollments` WRITE;
/*!40000 ALTER TABLE `Enrollments` DISABLE KEYS */;
INSERT INTO `Enrollments` VALUES (112284,'CS253','Sp26','1'),(112295,'CS253','Sp26','1'),(112306,'CS253','Sp26','1'),(112317,'CS253','Sp26','1'),(112328,'CS253','Sp26','1'),(112317,'CS321','Fa26','1'),(112328,'CS321','Fa26','1'),(112339,'CS321','Fa26','1'),(112340,'CS321','Fa26','1'),(112351,'CS321','Fa26','1'),(112233,'CS410','Fa26','1'),(112240,'CS410','Fa26','1'),(112251,'CS410','Fa26','1'),(112262,'CS410','Fa26','1'),(112273,'CS410','Fa26','1'),(112284,'CS410','Fa26','1'),(112295,'CS410','Fa26','1'),(112306,'CS410','Fa26','1'),(112317,'CS410','Fa26','1'),(112328,'CS410','Fa26','1'),(112339,'CS410','Fa26','1'),(112340,'CS410','Fa26','1'),(112233,'CS410','Fa26','2'),(112351,'CS410','Fa26','2'),(112362,'CS410','Fa26','2'),(112233,'CS410','Sp26','1'),(112240,'CS410','Sp26','1'),(112251,'CS410','Sp26','1'),(112262,'CS410','Sp26','1'),(112273,'CS410','Sp26','1'),(112284,'CS410','Sp26','1');
/*!40000 ALTER TABLE `Enrollments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `Grade`
--

DROP TABLE IF EXISTS `Grade`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `Grade` (
  `studentId` int NOT NULL,
  `courseNum` varchar(10) NOT NULL,
  `term` varchar(8) NOT NULL,
  `sectionNum` varchar(8) NOT NULL,
  `categoryName` varchar(50) NOT NULL,
  `assignmentName` varchar(100) NOT NULL,
  `score` decimal(6,2) NOT NULL,
  PRIMARY KEY (`studentId`,`courseNum`,`term`,`sectionNum`,`categoryName`,`assignmentName`),
  KEY `FK_Grade_Assignment` (`courseNum`,`term`,`sectionNum`,`categoryName`,`assignmentName`),
  CONSTRAINT `FK_Grade_Assignment` FOREIGN KEY (`courseNum`, `term`, `sectionNum`, `categoryName`, `assignmentName`) REFERENCES `Assignment` (`courseNum`, `term`, `sectionNum`, `categoryName`, `name`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `FK_Grade_Enrollment` FOREIGN KEY (`studentId`, `courseNum`, `term`, `sectionNum`) REFERENCES `Enrollments` (`studentId`, `courseNum`, `term`, `sectionNum`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `CK_Grade_Score` CHECK ((`score` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `Grade`
--

LOCK TABLES `Grade` WRITE;
/*!40000 ALTER TABLE `Grade` DISABLE KEYS */;
INSERT INTO `Grade` VALUES (112233,'CS410','Fa26','1','exam','Midterm',73.00),(112233,'CS410','Fa26','1','homework','HW1',73.00),(112233,'CS410','Fa26','1','homework','HW2',54.00),(112233,'CS410','Fa26','1','homework','HW3',60.00),(112233,'CS410','Sp26','1','exam','Final',65.00),(112233,'CS410','Sp26','1','exam','Midterm',73.00),(112233,'CS410','Sp26','1','homework','HW1',35.00),(112233,'CS410','Sp26','1','homework','HW2',37.00),(112233,'CS410','Sp26','1','project','Project',68.00),(112240,'CS410','Fa26','1','exam','Midterm',91.00),(112240,'CS410','Fa26','1','homework','HW1',83.00),(112240,'CS410','Fa26','1','homework','HW2',77.00),(112240,'CS410','Fa26','1','homework','HW3',77.00),(112240,'CS410','Fa26','1','homework','HW4',75.00),(112240,'CS410','Sp26','1','exam','Final',66.00),(112240,'CS410','Sp26','1','exam','Midterm',69.00),(112240,'CS410','Sp26','1','homework','HW1',37.00),(112240,'CS410','Sp26','1','homework','HW2',32.00),(112240,'CS410','Sp26','1','project','Project',76.00),(112251,'CS410','Fa26','1','exam','Midterm',89.00),(112251,'CS410','Fa26','1','homework','HW1',93.00),(112251,'CS410','Fa26','1','homework','HW2',82.00),(112251,'CS410','Fa26','1','homework','HW3',83.00),(112251,'CS410','Fa26','1','homework','HW4',91.00),(112251,'CS410','Sp26','1','exam','Final',74.00),(112251,'CS410','Sp26','1','exam','Midterm',69.00),(112251,'CS410','Sp26','1','homework','HW1',41.00),(112251,'CS410','Sp26','1','homework','HW2',36.00),(112251,'CS410','Sp26','1','project','Project',70.00),(112262,'CS410','Fa26','1','exam','Midterm',75.00),(112262,'CS410','Fa26','1','homework','HW1',94.00),(112262,'CS410','Fa26','1','homework','HW2',92.00),(112262,'CS410','Fa26','1','homework','HW3',83.00),(112262,'CS410','Sp26','1','exam','Final',73.00),(112262,'CS410','Sp26','1','exam','Midterm',76.00),(112262,'CS410','Sp26','1','homework','HW1',34.00),(112262,'CS410','Sp26','1','homework','HW2',31.00),(112262,'CS410','Sp26','1','project','Project',71.00),(112273,'CS410','Fa26','1','exam','Midterm',85.00),(112273,'CS410','Fa26','1','homework','HW1',85.00),(112273,'CS410','Fa26','1','homework','HW2',89.00),(112273,'CS410','Fa26','1','homework','HW3',96.00),(112273,'CS410','Fa26','1','homework','HW4',91.00),(112273,'CS410','Sp26','1','exam','Final',79.00),(112273,'CS410','Sp26','1','exam','Midterm',83.00),(112273,'CS410','Sp26','1','homework','HW1',40.00),(112273,'CS410','Sp26','1','homework','HW2',45.00),(112273,'CS410','Sp26','1','project','Project',78.00),(112284,'CS253','Sp26','1','exams','Exam1',86.00),(112284,'CS253','Sp26','1','labs','Lab1',7.00),(112284,'CS253','Sp26','1','labs','Lab2',10.00),(112284,'CS410','Fa26','1','exam','Midterm',95.00),(112284,'CS410','Fa26','1','homework','HW1',90.00),(112284,'CS410','Fa26','1','homework','HW2',100.00),(112284,'CS410','Fa26','1','homework','HW4',94.00),(112284,'CS410','Sp26','1','exam','Final',71.00),(112284,'CS410','Sp26','1','exam','Midterm',65.00),(112284,'CS410','Sp26','1','homework','HW1',38.00),(112284,'CS410','Sp26','1','homework','HW2',34.00),(112284,'CS410','Sp26','1','project','Project',74.00),(112295,'CS253','Sp26','1','exams','Exam1',94.00),(112295,'CS253','Sp26','1','labs','Lab1',8.00),(112295,'CS253','Sp26','1','labs','Lab2',10.00),(112295,'CS410','Fa26','1','exam','Midterm',69.00),(112295,'CS410','Fa26','1','homework','HW1',64.00),(112295,'CS410','Fa26','1','homework','HW2',61.00),(112295,'CS410','Fa26','1','homework','HW3',59.00),(112306,'CS253','Sp26','1','exams','Exam1',81.00),(112306,'CS253','Sp26','1','labs','Lab1',7.00),(112306,'CS253','Sp26','1','labs','Lab2',9.00),(112306,'CS410','Fa26','1','exam','Midterm',90.00),(112306,'CS410','Fa26','1','homework','HW1',93.00),(112306,'CS410','Fa26','1','homework','HW2',87.00),(112306,'CS410','Fa26','1','homework','HW3',100.00),(112306,'CS410','Fa26','1','homework','HW4',100.00),(112317,'CS253','Sp26','1','exams','Exam1',68.00),(112317,'CS253','Sp26','1','labs','Lab1',9.00),(112317,'CS253','Sp26','1','labs','Lab2',7.00),(112317,'CS321','Fa26','1','sprints','Sprint1',92.00),(112317,'CS410','Fa26','1','exam','Midterm',87.00),(112317,'CS410','Fa26','1','homework','HW1',99.00),(112317,'CS410','Fa26','1','homework','HW2',89.00),(112317,'CS410','Fa26','1','homework','HW3',87.00),(112317,'CS410','Fa26','1','homework','HW4',100.00),(112328,'CS253','Sp26','1','exams','Exam1',77.00),(112328,'CS253','Sp26','1','labs','Lab1',7.00),(112328,'CS253','Sp26','1','labs','Lab2',6.00),(112328,'CS321','Fa26','1','sprints','Sprint1',85.00),(112328,'CS410','Fa26','1','exam','Midterm',68.00),(112328,'CS410','Fa26','1','homework','HW1',50.00),(112328,'CS410','Fa26','1','homework','HW2',104.00),(112328,'CS410','Fa26','1','homework','HW3',58.00),(112339,'CS410','Fa26','1','exam','Midterm',61.00),(112339,'CS410','Fa26','1','homework','HW1',70.00),(112339,'CS410','Fa26','1','homework','HW2',68.00),(112339,'CS410','Fa26','1','homework','HW3',55.00),(112339,'CS410','Fa26','1','homework','HW4',55.00),(112351,'CS410','Fa26','2','exam','Midterm',80.00),(112351,'CS410','Fa26','2','homework','HW1',90.00),(112362,'CS410','Fa26','2','exam','Midterm',91.00),(112362,'CS410','Fa26','2','homework','HW1',75.00),(112362,'CS410','Fa26','2','homework','HW2',88.00),(112362,'CS410','Fa26','2','project','Project',95.00);
/*!40000 ALTER TABLE `Grade` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `Student`
--

DROP TABLE IF EXISTS `Student`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `Student` (
  `studentId` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `lastName` varchar(50) NOT NULL,
  `firstName` varchar(50) NOT NULL,
  PRIMARY KEY (`studentId`),
  UNIQUE KEY `UQ_Student_Username` (`username`),
  KEY `idx_student_name` (`lastName`,`firstName`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `Student`
--

LOCK TABLES `Student` WRITE;
/*!40000 ALTER TABLE `Student` DISABLE KEYS */;
INSERT INTO `Student` VALUES (112233,'jsmith','Smith','John'),(112240,'mgarcia','Garcia','Maria'),(112251,'tnguyen','Nguyen','Thanh'),(112262,'ejohnson','Johnson','Emily'),(112273,'dlee','Lee','Daniel'),(112284,'spatel','Patel','Sana'),(112295,'kwilliams','Williams','Kevin'),(112306,'abrown','Brown','Ashley'),(112317,'rmartinez','Martinez','Ricardo'),(112328,'lchen','Chen','Lily'),(112339,'ojones','Jones','Oliver'),(112340,'hkim','Kim','Hana'),(112351,'alice','Anderson','Alice'),(112362,'bwhite','White','Brian');
/*!40000 ALTER TABLE `Student` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Temporary view structure for view `StudentCategoryScore`
--

DROP TABLE IF EXISTS `StudentCategoryScore`;
/*!50001 DROP VIEW IF EXISTS `StudentCategoryScore`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `StudentCategoryScore` AS SELECT 
 1 AS `studentId`,
 1 AS `courseNum`,
 1 AS `term`,
 1 AS `sectionNum`,
 1 AS `categoryName`,
 1 AS `weight`,
 1 AS `numAssignments`,
 1 AS `numGraded`,
 1 AS `possible`,
 1 AS `attempted`,
 1 AS `earned`*/;
SET character_set_client = @saved_cs_client;

--
-- Temporary view structure for view `StudentCategoryWeighted`
--

DROP TABLE IF EXISTS `StudentCategoryWeighted`;
/*!50001 DROP VIEW IF EXISTS `StudentCategoryWeighted`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `StudentCategoryWeighted` AS SELECT 
 1 AS `studentId`,
 1 AS `courseNum`,
 1 AS `term`,
 1 AS `sectionNum`,
 1 AS `categoryName`,
 1 AS `weight`,
 1 AS `numAssignments`,
 1 AS `numGraded`,
 1 AS `possible`,
 1 AS `attempted`,
 1 AS `earned`,
 1 AS `totalFraction`,
 1 AS `attemptedFraction`,
 1 AS `totalWeightPct`,
 1 AS `attemptedWeightPct`*/;
SET character_set_client = @saved_cs_client;

--
-- Temporary view structure for view `StudentClassGrade`
--

DROP TABLE IF EXISTS `StudentClassGrade`;
/*!50001 DROP VIEW IF EXISTS `StudentClassGrade`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `StudentClassGrade` AS SELECT 
 1 AS `studentId`,
 1 AS `courseNum`,
 1 AS `term`,
 1 AS `sectionNum`,
 1 AS `totalGrade`,
 1 AS `attemptedGrade`*/;
SET character_set_client = @saved_cs_client;

--
-- Current Database: `cs410-project`
--

USE `cs410-project`;

--
-- Final view structure for view `StudentCategoryScore`
--

/*!50001 DROP VIEW IF EXISTS `StudentCategoryScore`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 SQL SECURITY INVOKER */
/*!50001 VIEW `StudentCategoryScore` AS select `e`.`studentId` AS `studentId`,`c`.`courseNum` AS `courseNum`,`c`.`term` AS `term`,`c`.`sectionNum` AS `sectionNum`,`c`.`name` AS `categoryName`,`c`.`weight` AS `weight`,count(`a`.`name`) AS `numAssignments`,count(`g`.`score`) AS `numGraded`,coalesce(sum(`a`.`pointVal`),0) AS `possible`,coalesce(sum((case when (`g`.`score` is not null) then `a`.`pointVal` end)),0) AS `attempted`,coalesce(sum(`g`.`score`),0) AS `earned` from (((`Enrollments` `e` join `Categories` `c` on(((`c`.`courseNum` = `e`.`courseNum`) and (`c`.`term` = `e`.`term`) and (`c`.`sectionNum` = `e`.`sectionNum`)))) left join `Assignment` `a` on(((`a`.`courseNum` = `c`.`courseNum`) and (`a`.`term` = `c`.`term`) and (`a`.`sectionNum` = `c`.`sectionNum`) and (`a`.`categoryName` = `c`.`name`)))) left join `Grade` `g` on(((`g`.`studentId` = `e`.`studentId`) and (`g`.`courseNum` = `a`.`courseNum`) and (`g`.`term` = `a`.`term`) and (`g`.`sectionNum` = `a`.`sectionNum`) and (`g`.`categoryName` = `a`.`categoryName`) and (`g`.`assignmentName` = `a`.`name`)))) group by `e`.`studentId`,`c`.`courseNum`,`c`.`term`,`c`.`sectionNum`,`c`.`name`,`c`.`weight` */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;

--
-- Final view structure for view `StudentCategoryWeighted`
--

/*!50001 DROP VIEW IF EXISTS `StudentCategoryWeighted`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 SQL SECURITY INVOKER */
/*!50001 VIEW `StudentCategoryWeighted` AS select `scs`.`studentId` AS `studentId`,`scs`.`courseNum` AS `courseNum`,`scs`.`term` AS `term`,`scs`.`sectionNum` AS `sectionNum`,`scs`.`categoryName` AS `categoryName`,`scs`.`weight` AS `weight`,`scs`.`numAssignments` AS `numAssignments`,`scs`.`numGraded` AS `numGraded`,`scs`.`possible` AS `possible`,`scs`.`attempted` AS `attempted`,`scs`.`earned` AS `earned`,(case when (`scs`.`possible` > 0) then (cast(`scs`.`earned` as double) / `scs`.`possible`) end) AS `totalFraction`,(case when (`scs`.`attempted` > 0) then (cast(`scs`.`earned` as double) / `scs`.`attempted`) end) AS `attemptedFraction`,(case when (`scs`.`possible` > 0) then ((cast(`scs`.`weight` as double) * 100) / sum((case when (`scs`.`possible` > 0) then `scs`.`weight` end)) OVER (PARTITION BY `scs`.`studentId`,`scs`.`courseNum`,`scs`.`term`,`scs`.`sectionNum` ) ) end) AS `totalWeightPct`,(case when (`scs`.`attempted` > 0) then ((cast(`scs`.`weight` as double) * 100) / sum((case when (`scs`.`attempted` > 0) then `scs`.`weight` end)) OVER (PARTITION BY `scs`.`studentId`,`scs`.`courseNum`,`scs`.`term`,`scs`.`sectionNum` ) ) end) AS `attemptedWeightPct` from `StudentCategoryScore` `scs` */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;

--
-- Final view structure for view `StudentClassGrade`
--

/*!50001 DROP VIEW IF EXISTS `StudentClassGrade`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 SQL SECURITY INVOKER */
/*!50001 VIEW `StudentClassGrade` AS select `StudentCategoryWeighted`.`studentId` AS `studentId`,`StudentCategoryWeighted`.`courseNum` AS `courseNum`,`StudentCategoryWeighted`.`term` AS `term`,`StudentCategoryWeighted`.`sectionNum` AS `sectionNum`,sum((`StudentCategoryWeighted`.`totalWeightPct` * `StudentCategoryWeighted`.`totalFraction`)) AS `totalGrade`,sum((`StudentCategoryWeighted`.`attemptedWeightPct` * `StudentCategoryWeighted`.`attemptedFraction`)) AS `attemptedGrade` from `StudentCategoryWeighted` group by `StudentCategoryWeighted`.`studentId`,`StudentCategoryWeighted`.`courseNum`,`StudentCategoryWeighted`.`term`,`StudentCategoryWeighted`.`sectionNum` */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed
