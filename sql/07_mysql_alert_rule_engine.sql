-- ============================================================
-- 告警规则引擎补齐脚本（适用于已初始化的旧库）
-- 说明：
--   1. alert_record 增加 recover_time 字段：告警条件恢复（不再命中规则）时回填恢复时间，为空表示仍未恢复；
--   2. 新增告警引擎相关的内置配置（分组「告警」），代码侧通过 ConfigService 按配置键实时读取，改完即时生效；
--   3. 配置项使用 INSERT IGNORE + uk_config_key 唯一约束去重，可重复执行；不指定主键 ID，避免与已有配置冲突；
--   4. 新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本；
--   5. 未执行本脚本也不影响功能，代码会自动回退到内置默认值。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

-- 1. 告警记录补恢复时间
ALTER TABLE `alert_record`
  ADD COLUMN `recover_time` DATETIME DEFAULT NULL COMMENT '恢复时间(告警条件解除时回填)' AFTER `alert_time`;

-- 2. 告警引擎配置
INSERT IGNORE INTO `sys_config`
  (`config_key`, `config_name`, `config_value`, `value_type`, `config_group`, `is_system`, `remark`) VALUES
  ('alert.cooldown-seconds',         '告警冷却时长(秒)',       '300', 'NUMBER', '告警', 1, '告警恢复后该时长内再次命中同一规则不重复告警, 避免频繁抖动刷屏'),
  ('alert.rule-cache-refresh-seconds', '告警规则缓存刷新间隔(秒)', '60', 'NUMBER', '告警', 1, '告警规则内存缓存刷新间隔, 规则增删改时会立即失效重建');
