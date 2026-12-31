-- ============================================================
-- 离线 / 静止超时告警参数补齐脚本（适用于已初始化的旧库）
-- 说明：
--   1. 两个配置项均为内置配置(is_system=1)：配置键不可改、不可删，但可在「配置管理」页面实时改值，改完即时生效；
--   2. 使用 INSERT IGNORE + uk_config_key 唯一约束去重，可重复执行；不指定主键 ID，避免与已有配置冲突；
--   3. 新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本；
--   4. 未执行本脚本也不影响功能，代码会自动回退到内置默认值。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

INSERT IGNORE INTO `sys_config`
  (`config_key`, `config_name`, `config_value`, `value_type`, `config_group`, `is_system`, `remark`) VALUES
  ('alert.offline-scan-seconds',   '离线告警扫描间隔(秒)',   '60', 'NUMBER', '告警', 1, '离线告警定时扫描间隔, 过小会增加数据库压力'),
  ('alert.stationary-speed-kmh',   '静止告警判定速度(km/h)', '3',  'NUMBER', '告警', 1, '上报速度不高于该值视为静止, 连续静止时长达到规则阈值即告警');
