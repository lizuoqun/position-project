-- ============================================================
-- 08 告警记录补处理信息 handle_remark
-- 修改内容：
--   1. alert_record 增加 handle_remark 字段：记录处理人填写的处理说明；
--   2. 已存在该列的环境无需重复执行（重复执行会报列已存在）；
--   3. 新库直接执行 01_mysql_business.sql 即可，无需执行本脚本。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

ALTER TABLE `alert_record`
  ADD COLUMN `handle_remark` VARCHAR(200) DEFAULT NULL COMMENT '处理信息(处理人填写)' AFTER `handle_time`;
