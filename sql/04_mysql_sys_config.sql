-- ============================================================
-- 系统参数配置表补齐脚本（适用于已初始化的旧库）
-- 说明：
--   1. 新建 sys_config 表（含 deleted 逻辑删除字段）并写入内置配置项；
--   2. 脚本可重复执行（CREATE TABLE IF NOT EXISTS + INSERT IGNORE）；
--   3. 新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

CREATE TABLE IF NOT EXISTS `sys_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `config_key`   VARCHAR(128) NOT NULL                COMMENT '配置键(唯一, 如 login.max-fail-count)',
  `config_name`  VARCHAR(128) NOT NULL                COMMENT '配置名称(如 登录失败锁定次数)',
  `config_value` VARCHAR(512) NOT NULL                COMMENT '配置值(统一存字符串, 读取时按 value_type 转换)',
  `value_type`   VARCHAR(16)  NOT NULL DEFAULT 'STRING' COMMENT '值类型: STRING/NUMBER/BOOLEAN/JSON',
  `config_group` VARCHAR(64)  NOT NULL DEFAULT '系统' COMMENT '配置分组(如 登录安全/页面刷新/设备上报/告警/系统)',
  `is_system`    TINYINT      NOT NULL DEFAULT 0      COMMENT '是否内置配置: 1是(配置键不可改、不可删) 0否',
  `status`       TINYINT      NOT NULL DEFAULT 1      COMMENT '状态: 1启用 0停用(停用后代码读取走默认值)',
  `remark`       VARCHAR(255) DEFAULT NULL            COMMENT '备注说明',
  `deleted`      TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`),
  KEY `idx_group` (`config_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统参数配置表';

INSERT IGNORE INTO `sys_config` (`id`, `config_key`, `config_name`, `config_value`, `value_type`, `config_group`, `is_system`, `remark`) VALUES
  (1, 'login.max-fail-count',             '登录失败锁定次数',     '5',   'NUMBER',  '登录安全', 1, '连续登录失败达到该次数后锁定账号, 0 表示不限制'),
  (2, 'login.lock-minutes',               '账号锁定时长(分钟)',   '30',  'NUMBER',  '登录安全', 1, '账号被锁定后自动解锁的时长(分钟)'),
  (3, 'home.stats.refresh-seconds',       '首页统计刷新间隔(秒)', '60',  'NUMBER',  '页面刷新', 1, '首页统计卡片自动刷新间隔, 0 表示不自动刷新'),
  (4, 'monitor.position.refresh-seconds', '实时监控刷新间隔(秒)', '5',   'NUMBER',  '页面刷新', 1, '实时监控页面位置轮询间隔(秒)'),
  (5, 'device.offline-timeout-seconds',   '设备离线判定超时(秒)', '300', 'NUMBER',  '设备上报', 1, '超过该时长未收到上报则判定设备离线'),
  (6, 'report.simulate.interval-seconds', '模拟上报默认间隔(秒)', '2',   'NUMBER',  '设备上报', 1, '模拟上报页面默认上报间隔(秒)'),
  (7, 'alert.speed-limit-kmh',            '超速告警默认阈值(km/h)', '60', 'NUMBER',  '告警',     1, '新增超速告警规则时的默认速度阈值'),
  (8, 'system.upload.max-size-mb',        '附件上传大小上限(MB)', '20',  'NUMBER',  '系统',     1, '单个附件允许上传的最大体积(MB)');
