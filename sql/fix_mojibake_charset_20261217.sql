-- ============================================================
-- 修复中文双重编码(mojibake)脚本 —— 仅执行一次！
-- 日期: 2026-12-17
-- 现象: 中文显示为 "ç¦»çº¿" "åœ¨çº¿" 这类乱码
-- 原因: 初始化脚本导入时客户端字符集为 latin1,
--       UTF-8 字节被当作 latin1 重新编码成了 utf8mb4
-- 原理: UTF-8字节 -> latin1 -> binary -> utf8mb4 (可逆还原)
-- 备份: sql/backup_before_charset_fix_20261217.sql
-- 注意: 本脚本【不可重复执行】, 二次执行会把已修复的中文变成 '?'
--       若数据库被 DROP 重建, 需重新导入 01_mysql_business.sql 后再执行本脚本
-- ============================================================

SET NAMES utf8mb4;
USE `position_platform`;

START TRANSACTION;

-- 字典类型表
UPDATE `sys_dict_type`
SET `dict_name` = CONVERT(CAST(CONVERT(`dict_name` USING latin1) AS BINARY) USING utf8mb4),
    `remark`    = CONVERT(CAST(CONVERT(`remark`    USING latin1) AS BINARY) USING utf8mb4);

-- 字典数据表
UPDATE `sys_dict_data`
SET `dict_label` = CONVERT(CAST(CONVERT(`dict_label` USING latin1) AS BINARY) USING utf8mb4),
    `remark`     = CONVERT(CAST(CONVERT(`remark`     USING latin1) AS BINARY) USING utf8mb4);

-- 角色表(同一批初始化脚本导入, 同样受影响)
UPDATE `sys_role`
SET `role_name` = CONVERT(CAST(CONVERT(`role_name` USING latin1) AS BINARY) USING utf8mb4),
    `remark`    = CONVERT(CAST(CONVERT(`remark`    USING latin1) AS BINARY) USING utf8mb4);

-- 权限/菜单表(同一批初始化脚本导入, 同样受影响)
UPDATE `sys_permission`
SET `perm_name` = CONVERT(CAST(CONVERT(`perm_name` USING latin1) AS BINARY) USING utf8mb4);

COMMIT;
