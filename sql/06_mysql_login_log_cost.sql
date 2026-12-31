-- ============================================================
-- 登录日志补齐脚本：新增登录接口耗时字段（适用于已初始化的旧库）
-- 说明：
--   1. sys_login_log 增加 cost_ms 字段，记录登录接口耗时（毫秒），仅登录事件有值；
--   2. 新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

ALTER TABLE `sys_login_log`
  ADD COLUMN `cost_ms` INT DEFAULT NULL COMMENT '登录接口耗时(毫秒)' AFTER `msg`;
