-- ============================================================
-- 设备位置上报与实时监控平台 —— MySQL 业务库建表脚本
-- 版本: v0.1  日期: 2026-12-17
-- 说明: 本库只存业务数据(用户/角色/权限/设备/日志/围栏/告警)
--       实时位置在 Redis, 轨迹点在 TDengine, 均不在本库
-- 环境: MySQL 8.0+  字符集 utf8mb4  引擎 InnoDB
-- ============================================================

-- 关键: 必须显式声明客户端字符集为 utf8mb4!
-- 否则用 mysql 命令行/某些图形工具导入时, 客户端默认 latin1 会把
-- 本文件的 UTF-8 中文按 latin1 重新编码, 导致库里出现 "ç¦»çº¿" 这类双重编码乱码。
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `position_platform`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_general_ci;

USE `position_platform`;

-- ------------------------------------------------------------
-- 一、用户与权限 (RBAC)
-- ------------------------------------------------------------

-- 1.1 系统用户表
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`        VARCHAR(64)  NOT NULL                COMMENT '登录账号',
  `password_hash`   VARCHAR(128) NOT NULL                COMMENT '密码哈希(BCrypt)',
  `nickname`        VARCHAR(64)  DEFAULT NULL            COMMENT '昵称',
  `phone`           VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
  `email`           VARCHAR(128) DEFAULT NULL            COMMENT '邮箱',
  `avatar`          VARCHAR(255) DEFAULT NULL            COMMENT '头像URL',
  `status`          TINYINT      NOT NULL DEFAULT 1      COMMENT '状态: 1正常 0禁用',
  `session_version` INT         NOT NULL DEFAULT 0      COMMENT '会话版本号, 登录时+1, 用于单点登录踢下线',
  `last_login_ip`   VARCHAR(64)  DEFAULT NULL            COMMENT '最后登录IP',
  `last_login_time` DATETIME     DEFAULT NULL            COMMENT '最后登录时间',
  `deleted`         TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 1.2 角色表
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name`  VARCHAR(64) NOT NULL                COMMENT '角色名称',
  `role_code`  VARCHAR(64) NOT NULL                COMMENT '角色标识(如 ADMIN)',
  `sort`       INT         DEFAULT 0               COMMENT '显示排序',
  `status`     TINYINT     NOT NULL DEFAULT 1      COMMENT '状态: 1正常 0禁用',
  `remark`     VARCHAR(255) DEFAULT NULL           COMMENT '备注',
  `deleted`    TINYINT     NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 1.3 权限表(菜单/按钮)
DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `parent_id`  BIGINT       NOT NULL DEFAULT 0      COMMENT '父级ID, 0为顶级',
  `perm_name`  VARCHAR(64)  NOT NULL                COMMENT '权限名称',
  `perm_type`  TINYINT      NOT NULL                COMMENT '类型: 1目录 2菜单 3按钮',
  `perm_code`  VARCHAR(128) DEFAULT NULL            COMMENT '权限标识(如 device:add)',
  `path`       VARCHAR(255) DEFAULT NULL            COMMENT '前端路由路径',
  `component`  VARCHAR(255) DEFAULT NULL            COMMENT '前端组件路径',
  `icon`       VARCHAR(64)  DEFAULT NULL            COMMENT '菜单图标',
  `sort`       INT          DEFAULT 0               COMMENT '排序',
  `visible`    TINYINT      DEFAULT 1               COMMENT '是否显示: 1是 0否',
  `status`     TINYINT      NOT NULL DEFAULT 1      COMMENT '状态: 1正常 0禁用',
  `deleted`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表(菜单/按钮)';

-- 1.4 用户-角色关联表
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
  `id`      BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
  KEY `idx_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联表';

-- 1.5 角色-权限关联表
DROP TABLE IF EXISTS `sys_role_permission`;
CREATE TABLE `sys_role_permission` (
  `id`            BIGINT NOT NULL AUTO_INCREMENT,
  `role_id`       BIGINT NOT NULL COMMENT '角色ID',
  `permission_id` BIGINT NOT NULL COMMENT '权限ID',
  `deleted`       TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`, `permission_id`),
  KEY `idx_permission` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联表';

-- ------------------------------------------------------------
-- 二、设备与分组
-- ------------------------------------------------------------

-- 2.1 设备分组表
DROP TABLE IF EXISTS `device_group`;
CREATE TABLE `device_group` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分组ID',
  `group_name` VARCHAR(128) NOT NULL                COMMENT '分组名称',
  `owner_id`   BIGINT       DEFAULT NULL            COMMENT '所属用户ID',
  `parent_id`  BIGINT       NOT NULL DEFAULT 0      COMMENT '父分组ID, 0为顶级',
  `sort`       INT          DEFAULT 0               COMMENT '排序',
  `deleted`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_owner` (`owner_id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备分组表';

-- 2.2 设备主表
-- 注: last_lng/last_lat 是 Redis 最新位置的冗余快照, 便于列表页展示, 以 Redis 为准
DROP TABLE IF EXISTS `device`;
CREATE TABLE `device` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '设备ID',
  `device_no`        VARCHAR(64)   NOT NULL                COMMENT '设备编号(业务唯一标识)',
  `device_name`      VARCHAR(128)  DEFAULT NULL            COMMENT '设备名称',
  `imei`             VARCHAR(32)   DEFAULT NULL            COMMENT 'IMEI',
  `model`            VARCHAR(64)   DEFAULT NULL            COMMENT '设备型号',
  `sim_no`           VARCHAR(32)   DEFAULT NULL            COMMENT 'SIM卡号',
  `firmware_version` VARCHAR(32)   DEFAULT NULL            COMMENT '固件版本',
  `mqtt_token`       VARCHAR(255)  DEFAULT NULL            COMMENT 'MQTT上报鉴权Token',
  `owner_id`         BIGINT        DEFAULT NULL            COMMENT '所属用户ID',
  `group_id`         BIGINT        DEFAULT NULL            COMMENT '分组ID',
  `status`           TINYINT       NOT NULL DEFAULT 0      COMMENT '状态: 0离线 1在线 2故障 3停用',
  `last_lng`         DECIMAL(10,7) DEFAULT NULL            COMMENT '最后经度(WGS84), Redis快照',
  `last_lat`         DECIMAL(10,7) DEFAULT NULL            COMMENT '最后纬度(WGS84), Redis快照',
  `last_report_time` DATETIME      DEFAULT NULL            COMMENT '最后上报时间',
  `deleted`          TINYINT       NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_no` (`device_no`),
  KEY `idx_owner` (`owner_id`),
  KEY `idx_group` (`group_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备主表';

-- 2.3 用户-设备绑定表(数据权限核心)
-- 用户只能查看/操作与自己有绑定关系的设备; 管理员通过角色跳过此限制
DROP TABLE IF EXISTS `user_device`;
CREATE TABLE `user_device` (
  `id`            BIGINT NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT NOT NULL COMMENT '用户ID',
  `device_id`     BIGINT NOT NULL COMMENT '设备ID',
  `relation_type` TINYINT NOT NULL DEFAULT 1 COMMENT '关系: 1拥有 2被授权查看',
  `deleted`       TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是',
  `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_device` (`user_id`, `device_id`),
  KEY `idx_device` (`device_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-设备绑定表(数据权限)';

-- 2.4 设备位置上报表
-- 记录每次设备上报的位置及状态参数, 同时回写 device 表的最后位置快照
DROP TABLE IF EXISTS `device_report`;
CREATE TABLE `device_report` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '上报ID',
  `device_id`   BIGINT        NOT NULL                COMMENT '设备ID',
  `device_no`   VARCHAR(64)   NOT NULL                COMMENT '设备编号(冗余)',
  `lng`         DECIMAL(10,7) NOT NULL                COMMENT '经度(WGS84)',
  `lat`         DECIMAL(10,7) NOT NULL                COMMENT '纬度(WGS84)',
  `altitude`    DECIMAL(10,2) DEFAULT NULL            COMMENT '海拔(米)',
  `speed`       DECIMAL(8,2)  DEFAULT NULL            COMMENT '速度(km/h)',
  `direction`   INT           DEFAULT NULL            COMMENT '方向角(0-359度)',
  `accuracy`    DECIMAL(8,2)  DEFAULT NULL            COMMENT '定位精度(米)',
  `battery`     TINYINT       DEFAULT NULL            COMMENT '电量(0-100)',
  `report_time` DATETIME      NOT NULL                COMMENT '上报时间',
  `deleted`     TINYINT       NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  PRIMARY KEY (`id`),
  KEY `idx_device_time` (`device_id`, `report_time`),
  KEY `idx_report_time` (`report_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备位置上报表';

-- ------------------------------------------------------------
-- 三、日志
-- ------------------------------------------------------------

-- 3.1 登录日志表(含踢下线记录)
DROP TABLE IF EXISTS `sys_login_log`;
CREATE TABLE `sys_login_log` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT       DEFAULT NULL COMMENT '用户ID',
  `username`   VARCHAR(64)  DEFAULT NULL COMMENT '登录账号',
  `ip`         VARCHAR(64)  DEFAULT NULL COMMENT 'IP地址',
  `user_agent` VARCHAR(255) DEFAULT NULL COMMENT 'User-Agent',
  `event_type` TINYINT      NOT NULL DEFAULT 1 COMMENT '事件: 1登录 2登出 3被顶下线',
  `status`     TINYINT      DEFAULT NULL COMMENT '结果: 1成功 0失败',
  `msg`        VARCHAR(255) DEFAULT NULL COMMENT '提示信息/被踢原因',
  `cost_ms`    INT          DEFAULT NULL COMMENT '登录接口耗时(毫秒)',
  `deleted`    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是',
  `login_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '事件时间',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_time` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志表';

-- 3.2 操作日志表
-- 生产环境建议按月分区: PARTITION BY RANGE (TO_DAYS(oper_time))
DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `module`        VARCHAR(64)  DEFAULT NULL COMMENT '操作模块',
  `type`          VARCHAR(32)  DEFAULT NULL COMMENT '操作类型(增删改查/导出)',
  `description`   VARCHAR(255) DEFAULT NULL COMMENT '操作描述',
  `method`        VARCHAR(255) DEFAULT NULL COMMENT '请求方法',
  `request_url`   VARCHAR(512) DEFAULT NULL COMMENT '请求URL',
  `user_id`       BIGINT       DEFAULT NULL COMMENT '操作人ID',
  `username`      VARCHAR(64)  DEFAULT NULL COMMENT '操作人账号',
  `ip`            VARCHAR(64)  DEFAULT NULL COMMENT '操作IP',
  `user_agent`    VARCHAR(255) DEFAULT NULL COMMENT 'User-Agent',
  `request_param` TEXT         DEFAULT NULL COMMENT '请求参数(敏感字段已脱敏)',
  `status`        TINYINT      DEFAULT NULL COMMENT '结果: 1成功 0失败',
  `error_msg`     TEXT         DEFAULT NULL COMMENT '错误信息',
  `cost_ms`       INT          DEFAULT NULL COMMENT '耗时(毫秒)',
  `deleted`       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是',
  `oper_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_oper_time` (`oper_time`),
  KEY `idx_user` (`user_id`),
  KEY `idx_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ------------------------------------------------------------
-- 四、数据字典 (消除魔法值, 前端下拉/状态回显统一从字典读取)
-- ------------------------------------------------------------

-- 4.1 字典类型表
DROP TABLE IF EXISTS `sys_dict_type`;
CREATE TABLE `sys_dict_type` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字典类型ID',
  `dict_name`  VARCHAR(128) NOT NULL                COMMENT '字典名称(如: 设备状态)',
  `dict_type`  VARCHAR(128) NOT NULL                COMMENT '字典类型标识(如: device_status)',
  `status`     TINYINT      NOT NULL DEFAULT 1      COMMENT '状态: 1正常 0停用',
  `remark`     VARCHAR(255) DEFAULT NULL            COMMENT '备注',
  `deleted`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型表';

-- 4.2 字典数据表(一条记录 = 一个"魔法值 → 中文"映射)
-- 例: dict_type=device_status, dict_value=1, dict_label=在线
DROP TABLE IF EXISTS `sys_dict_data`;
CREATE TABLE `sys_dict_data` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字典数据ID',
  `dict_type`  VARCHAR(128) NOT NULL                COMMENT '字典类型(关联 sys_dict_type.dict_type)',
  `dict_value` VARCHAR(64)  NOT NULL                COMMENT '字典值(即魔法值, 如 1)',
  `dict_label` VARCHAR(128) NOT NULL                COMMENT '显示文本(中文, 如 在线)',
  `dict_sort`  INT          DEFAULT 0               COMMENT '显示排序',
  `css_class`  VARCHAR(64)  DEFAULT NULL            COMMENT '样式类(如 success/danger/warning, 前端标签着色)',
  `is_default` TINYINT      DEFAULT 0               COMMENT '是否默认: 1是 0否',
  `status`     TINYINT      NOT NULL DEFAULT 1      COMMENT '状态: 1正常 0停用',
  `remark`     VARCHAR(255) DEFAULT NULL            COMMENT '备注',
  `deleted`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_value` (`dict_type`, `dict_value`),
  KEY `idx_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典数据表(魔法值-中文映射)';

-- 4.3 系统参数配置表(运行期可动态调整的内部参数, 代码按 config_key 读取)
-- 例: config_key=login.max-fail-count, config_value=5, value_type=NUMBER
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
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

-- ------------------------------------------------------------
-- 五、文件存储 (MinIO) 元数据
--   文件本体存 MinIO, 本表只记录元数据; sys_user.avatar 存 file_url
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_file`;
CREATE TABLE `sys_file` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `file_name`     VARCHAR(255) NOT NULL                COMMENT '原始文件名',
  `object_name`   VARCHAR(512) NOT NULL                COMMENT 'MinIO对象名(含路径, 如 avatar/2026/12/xxx.png)',
  `bucket`        VARCHAR(64)  NOT NULL                COMMENT '存储桶名',
  `file_url`      VARCHAR(512) DEFAULT NULL            COMMENT '访问URL(公开读)或对象键',
  `file_size`     BIGINT       DEFAULT NULL            COMMENT '文件大小(字节)',
  `content_type`  VARCHAR(128) DEFAULT NULL            COMMENT 'MIME类型(如 image/png)',
  `biz_type`      VARCHAR(64)  DEFAULT NULL            COMMENT '业务类型: avatar/device_image/attachment',
  `biz_id`        BIGINT       DEFAULT NULL            COMMENT '关联业务ID(如用户ID)',
  `upload_user`   BIGINT       DEFAULT NULL            COMMENT '上传用户ID',
  `deleted`       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_object` (`object_name`),
  KEY `idx_biz` (`biz_type`, `biz_id`),
  KEY `idx_upload_user` (`upload_user`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件存储元数据表(MinIO)';

-- ------------------------------------------------------------
-- 六、告警相关 (二期, 可先建表备用)
-- ------------------------------------------------------------

-- 6.1 电子围栏表
DROP TABLE IF EXISTS `geofence`;
CREATE TABLE `geofence` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '围栏ID',
  `fence_name`  VARCHAR(128)  NOT NULL                COMMENT '围栏名称',
  `user_id`     BIGINT        NOT NULL                COMMENT '所属用户ID',
  `fence_type`  TINYINT       NOT NULL                COMMENT '类型: 1圆形 2多边形',
  `center_lng`  DECIMAL(10,7) DEFAULT NULL            COMMENT '圆心经度(圆形)',
  `center_lat`  DECIMAL(10,7) DEFAULT NULL            COMMENT '圆心纬度(圆形)',
  `radius`      INT           DEFAULT NULL            COMMENT '半径(米, 圆形)',
  `points`      TEXT          DEFAULT NULL            COMMENT '顶点坐标JSON数组(多边形)',
  `alert_type`  TINYINT       DEFAULT 3               COMMENT '告警: 1进入 2离开 3进出都告警',
  `status`      TINYINT       NOT NULL DEFAULT 1      COMMENT '状态: 1启用 0停用',
  `color`       VARCHAR(20)   NOT NULL DEFAULT '#409EFF' COMMENT '围栏颜色',
  `remark`      VARCHAR(500)  DEFAULT NULL            COMMENT '备注',
  `deleted`     TINYINT       NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子围栏表';

-- 6.2 告警规则表
DROP TABLE IF EXISTS `alert_rule`;
CREATE TABLE `alert_rule` (
  `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  `user_id`      BIGINT      NOT NULL                COMMENT '所属用户ID',
  `rule_name`    VARCHAR(128) NOT NULL               COMMENT '规则名称',
  `alert_type`   TINYINT     NOT NULL                COMMENT '类型: 1离线 2超速 3越界 4静止超时 5低电量',
  `threshold`    DECIMAL(10,2) DEFAULT NULL          COMMENT '阈值(速度km/h或电量%)',
  `device_scope` TINYINT     NOT NULL DEFAULT 1      COMMENT '范围: 1全部设备 2指定设备',
  `device_ids`   TEXT        DEFAULT NULL            COMMENT '指定设备ID列表JSON',
  `notice_way`   VARCHAR(64) DEFAULT NULL            COMMENT '通知方式: station,sms,email',
  `status`       TINYINT     NOT NULL DEFAULT 1      COMMENT '状态: 1启用 0停用',
  `deleted`      TINYINT     NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  `created_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警规则表';

-- 6.3 告警记录表
DROP TABLE IF EXISTS `alert_record`;
CREATE TABLE `alert_record` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '告警ID',
  `rule_id`        BIGINT        DEFAULT NULL            COMMENT '触发的规则ID',
  `user_id`        BIGINT        NOT NULL                COMMENT '所属用户ID',
  `device_id`      BIGINT        NOT NULL                COMMENT '设备ID',
  `device_no`      VARCHAR(64)   DEFAULT NULL            COMMENT '设备编号(冗余)',
  `alert_type`     TINYINT       NOT NULL                COMMENT '告警类型',
  `alert_content`  VARCHAR(255)  DEFAULT NULL            COMMENT '告警内容',
  `lng`            DECIMAL(10,7) DEFAULT NULL            COMMENT '告警时经度',
  `lat`            DECIMAL(10,7) DEFAULT NULL            COMMENT '告警时纬度',
  `handle_status`  TINYINT       NOT NULL DEFAULT 0      COMMENT '处理状态: 0未处理 1已处理 2已忽略',
  `handle_user`    BIGINT        DEFAULT NULL            COMMENT '处理人ID',
  `handle_time`    DATETIME      DEFAULT NULL            COMMENT '处理时间',
  `handle_remark`  VARCHAR(200)  DEFAULT NULL            COMMENT '处理信息(处理人填写)',
  `alert_time`     DATETIME      NOT NULL                COMMENT '告警发生时间',
  `recover_time`   DATETIME      DEFAULT NULL            COMMENT '恢复时间(告警条件解除时回填)',
  `deleted`        TINYINT       NOT NULL DEFAULT 0      COMMENT '逻辑删除: 0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_device` (`device_id`),
  KEY `idx_alert_time` (`alert_time`),
  KEY `idx_handle` (`handle_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警记录表';

-- ============================================================
-- 七、初始化数据 (原型演示用, 上线前请修改密码)
-- ============================================================

-- 7.1 角色
INSERT INTO `sys_role` (`id`, `role_name`, `role_code`, `sort`, `remark`) VALUES
  (1, '超级管理员', 'SUPER_ADMIN', 1, '全部权限, 可查看所有设备'),
  (2, '普通用户',   'USER',        2, '仅可查看/操作自己绑定的设备');

-- 7.2 管理员账号 (密码为 admin123 的 BCrypt 值, 实际部署请替换)
INSERT INTO `sys_user` (`id`, `username`, `password_hash`, `nickname`, `status`) VALUES
  (1, 'admin', '$2a$10$adPMQ/5kEd/WOA/FMHmRTeMY5CUv5Qbw.eMrAaJfkx0498yBVa/zi', '系统管理员', 1);

INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 7.3 权限种子数据（目录/菜单/按钮，perm_code 为接口级鉴权标识）
INSERT INTO `sys_permission` (`id`, `parent_id`, `perm_name`, `perm_type`, `perm_code`, `path`, `icon`, `sort`) VALUES
  (12, 0, '首页', 2, 'home:view', '/home', 'House', 0),
  (1, 0, '实时监控', 2, 'monitor:view', '/monitor', 'Location', 1),
  (7, 0, '轨迹回放', 2, 'track:view', '/track', 'Route', 2),
  (2, 0, '设备管理', 1, NULL, '/device', 'Cpu', 3),
  (13, 0, '模拟上报', 2, 'report:view', '/report', 'Promotion', 4),
  (14, 0, '围栏预警管理', 1, NULL, '/fence-alert', 'WarningFilled', 5),
  (17, 0, '数据大屏', 2, 'screen:view', '/screen', 'DataBoard', 6),
  (18, 0, '系统日志', 1, NULL, '/system-log', 'Document', 7),
  (8, 0, '系统管理', 1, NULL, '/system', 'Setting', 8),
  (3, 2, '设备列表', 2, 'device:list', '/device/list', NULL, 1),
  (4, 2, '新增设备', 3, 'device:add', NULL, NULL, 2),
  (5, 2, '编辑设备', 3, 'device:edit', NULL, NULL, 3),
  (6, 2, '删除设备', 3, 'device:del', NULL, NULL, 4),
  (20, 2, '导出设备', 3, 'device:export', NULL, NULL, 5),
  (21, 2, '分配授权用户', 3, 'device:assign', NULL, NULL, 6),
  (22, 2, '查看设备分组', 3, 'device-group:list', NULL, NULL, 7),
  (23, 2, '新增设备分组', 3, 'device-group:add', NULL, NULL, 8),
  (24, 2, '编辑设备分组', 3, 'device-group:edit', NULL, NULL, 9),
  (25, 2, '删除设备分组', 3, 'device-group:del', NULL, NULL, 10),
  (26, 13, '提交模拟上报', 3, 'report:submit', NULL, NULL, 1),
  (15, 14, '围栏管理', 2, 'geofence:list', '/geofence', 'Aim', 1),
  (16, 14, '预警管理', 2, 'alert:list', '/alert', 'Bell', 2),
  (27, 15, '新增围栏', 3, 'geofence:add', NULL, NULL, 1),
  (28, 15, '编辑围栏', 3, 'geofence:edit', NULL, NULL, 2),
  (29, 15, '删除围栏', 3, 'geofence:del', NULL, NULL, 3),
  (30, 16, '处理告警', 3, 'alert:handle', NULL, NULL, 1),
  (31, 16, '删除告警', 3, 'alert:del', NULL, NULL, 2),
  (32, 16, '查看预警规则', 3, 'alert-rule:list', NULL, NULL, 3),
  (33, 16, '新增预警规则', 3, 'alert-rule:add', NULL, NULL, 4),
  (34, 16, '编辑预警规则', 3, 'alert-rule:edit', NULL, NULL, 5),
  (35, 16, '删除预警规则', 3, 'alert-rule:del', NULL, NULL, 6),
  (19, 18, '登录日志', 2, 'sys:loginlog', '/login-log', 'Tickets', 1),
  (11, 18, '操作日志', 2, 'sys:operlog', '/oper-log', 'Notebook', 2),
  (9, 8, '用户管理', 2, 'sys:user', '/system/user', 'User', 1),
  (36, 9, '新增用户', 3, 'sys:user:add', NULL, NULL, 1),
  (37, 9, '编辑用户', 3, 'sys:user:edit', NULL, NULL, 2),
  (38, 9, '删除用户', 3, 'sys:user:del', NULL, NULL, 3),
  (39, 9, '重置用户密码', 3, 'sys:user:reset', NULL, NULL, 4),
  (10, 8, '角色管理', 2, 'sys:role', '/system/role', 'UserFilled', 2),
  (40, 10, '新增角色', 3, 'sys:role:add', NULL, NULL, 1),
  (41, 10, '编辑角色', 3, 'sys:role:edit', NULL, NULL, 2),
  (42, 10, '删除角色', 3, 'sys:role:del', NULL, NULL, 3),
  (43, 10, '角色授权', 3, 'sys:role:assign', NULL, NULL, 4),
  (44, 8, '权限管理', 2, 'sys:permission', '/system/permission', 'Lock', 3),
  (45, 44, '新增权限', 3, 'sys:permission:add', NULL, NULL, 1),
  (46, 44, '编辑权限', 3, 'sys:permission:edit', NULL, NULL, 2),
  (47, 44, '删除权限', 3, 'sys:permission:del', NULL, NULL, 3),
  (48, 8, '字典管理', 2, 'sys:dict', '/system/dict', 'Collection', 4),
  (49, 48, '新增字典', 3, 'sys:dict:add', NULL, NULL, 1),
  (50, 48, '编辑字典', 3, 'sys:dict:edit', NULL, NULL, 2),
  (51, 48, '删除字典', 3, 'sys:dict:del', NULL, NULL, 3),
  (52, 8, '配置管理', 2, 'sys:config', '/system/config', 'Operation', 5),
  (53, 52, '新增配置', 3, 'sys:config:add', NULL, NULL, 1),
  (54, 52, '编辑配置', 3, 'sys:config:edit', NULL, NULL, 2),
  (55, 52, '删除配置', 3, 'sys:config:del', NULL, NULL, 3);

-- 超级管理员拥有全部权限
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`)
  SELECT 1, `id` FROM `sys_permission` WHERE `deleted` = 0;

-- 普通用户默认拥有业务功能权限（数据范围仍限于本人绑定设备/数据），系统管理类权限不默认授予
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`)
  SELECT 2, `id` FROM `sys_permission`
  WHERE `deleted` = 0 AND `perm_code` IN (
    'home:view',
    'monitor:view',
    'track:view',
    'device:list',
    'device:add',
    'device:edit',
    'device:del',
    'device:export',
    'device:assign',
    'device-group:list',
    'device-group:add',
    'device-group:edit',
    'device-group:del',
    'report:view',
    'report:submit',
    'geofence:list',
    'geofence:add',
    'geofence:edit',
    'geofence:del',
    'alert:list',
    'alert:handle',
    'alert:del',
    'alert-rule:list',
    'alert-rule:add',
    'alert-rule:edit',
    'alert-rule:del',
    'screen:view'
  );

-- 7.4 字典类型
INSERT INTO `sys_dict_type` (`id`, `dict_name`, `dict_type`, `remark`) VALUES
  (1, '设备状态',   'device_status',   'device.status 状态回显'),
  (2, '用户状态',   'user_status',     'sys_user.status'),
  (3, '告警类型',   'alert_type',      'alert_rule/alert_record.alert_type'),
  (4, '围栏类型',   'fence_type',      'geofence.fence_type'),
  (5, '告警处理状态', 'alert_handle',  'alert_record.handle_status'),
  (6, '用户设备关系', 'user_device_rel', 'user_device.relation_type'),
  (7, '日志事件类型', 'login_event',   'sys_login_log.event_type');

-- 7.5 字典数据 (魔法值 → 中文)
-- 设备状态
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`, `css_class`, `is_default`) VALUES
  ('device_status', '0', '离线', 1, 'info',    1),
  ('device_status', '1', '在线', 2, 'success', 0),
  ('device_status', '2', '故障', 3, 'danger',  0),
  ('device_status', '3', '停用', 4, 'warning', 0);
-- 用户状态
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`, `css_class`, `is_default`) VALUES
  ('user_status', '0', '禁用', 1, 'danger',  0),
  ('user_status', '1', '正常', 2, 'success', 1);
-- 告警类型
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`, `css_class`) VALUES
  ('alert_type', '1', '设备离线', 1, 'info'),
  ('alert_type', '2', '超速',     2, 'warning'),
  ('alert_type', '3', '越界',     3, 'danger'),
  ('alert_type', '4', '静止超时', 4, 'warning'),
  ('alert_type', '5', '低电量',   5, 'warning');
-- 围栏类型
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`) VALUES
  ('fence_type', '1', '圆形',   1),
  ('fence_type', '2', '多边形', 2);
-- 告警处理状态
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`, `css_class`) VALUES
  ('alert_handle', '0', '未处理', 1, 'danger'),
  ('alert_handle', '1', '已处理', 2, 'success'),
  ('alert_handle', '2', '已忽略', 3, 'info');
-- 用户设备关系
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`) VALUES
  ('user_device_rel', '1', '所有者',   1),
  ('user_device_rel', '2', '被授权查看', 2);
-- 日志事件类型
INSERT INTO `sys_dict_data` (`dict_type`, `dict_value`, `dict_label`, `dict_sort`) VALUES
  ('login_event', '1', '登录',     1),
  ('login_event', '2', '登出',     2),
  ('login_event', '3', '被顶下线', 3);

-- 7.6 系统参数配置(内置配置: 可改配置值, 配置键不可改, 不可删除)
INSERT INTO `sys_config` (`id`, `config_key`, `config_name`, `config_value`, `value_type`, `config_group`, `is_system`, `remark`) VALUES
  (1, 'login.max-fail-count',             '登录失败锁定次数',     '5',   'NUMBER',  '登录安全', 1, '连续登录失败达到该次数后锁定账号, 0 表示不限制'),
  (2, 'login.lock-minutes',               '账号锁定时长(分钟)',   '30',  'NUMBER',  '登录安全', 1, '账号被锁定后自动解锁的时长(分钟)'),
  (3, 'home.stats.refresh-seconds',       '首页统计刷新间隔(秒)', '60',  'NUMBER',  '页面刷新', 1, '首页统计卡片自动刷新间隔, 0 表示不自动刷新'),
  (4, 'monitor.position.refresh-seconds', '实时监控刷新间隔(秒)', '5',   'NUMBER',  '页面刷新', 1, '实时监控页面位置轮询间隔(秒)'),
  (5, 'device.offline-timeout-seconds',   '设备离线判定超时(秒)', '300', 'NUMBER',  '设备上报', 1, '超过该时长未收到上报则判定设备离线'),
  (6, 'report.simulate.interval-seconds', '模拟上报默认间隔(秒)', '2',   'NUMBER',  '设备上报', 1, '模拟上报页面默认上报间隔(秒)'),
  (7, 'alert.speed-limit-kmh',            '超速告警默认阈值(km/h)', '60', 'NUMBER',  '告警',     1, '新增超速告警规则时的默认速度阈值'),
  (8, 'system.upload.max-size-mb',        '附件上传大小上限(MB)', '20',  'NUMBER',  '系统',     1, '单个附件允许上传的最大体积(MB)'),
  (9, 'track.simplify.tolerance-meters',        '抽稀垂距容差(米)',     '5',   'NUMBER', '轨迹回放', 1, 'Douglas-Peucker 抽稀容差, 越大保留点越少(建议 3-10)'),
  (10, 'track.simplify.min-points',              '抽稀最少点数',         '200', 'NUMBER', '轨迹回放', 1, '轨迹点数量不超过该值时不做抽稀'),
  (11, 'track.simplify.max-jump-speed-kmh',      '漂移判定速度上限(km/h)', '200', 'NUMBER', '轨迹回放', 1, '相邻点推算速度超过该值且位移超限时判定为 GPS 漂移点并剔除'),
  (12, 'track.simplify.max-jump-distance-meters', '漂移判定最小位移(米)', '200', 'NUMBER', '轨迹回放', 1, '位移小于该值时不按漂移处理, 避免误删正常点'),
  (13, 'track.simplify.max-accuracy-meters',     '定位精度上限(米)',     '50',  'NUMBER', '轨迹回放', 1, '定位精度差于该值的点将被剔除'),
  (14, 'track.simplify.duplicate-distance-meters', '重复点判定距离(米)', '1',   'NUMBER', '轨迹回放', 1, '与上一点距离小于该值且在时间窗口内视为重复上报'),
  (15, 'track.simplify.duplicate-seconds',       '重复点判定时间窗口(秒)', '60', 'NUMBER', '轨迹回放', 1, '与重复点判定距离配合使用'),
  (16, 'track.simplify.stationary-speed-kmh',    '静止判定速度(km/h)',   '3',   'NUMBER', '轨迹回放', 1, '速度低于该值且停留在簇半径内的连续点仅保留首末'),
  (17, 'track.simplify.stationary-radius-meters', '静止点簇半径(米)',    '20',  'NUMBER', '轨迹回放', 1, '判定为同一静止点簇的空间半径'),
  (18, 'alert.offline-scan-seconds',              '离线告警扫描间隔(秒)', '60',  'NUMBER', '告警',     1, '离线告警定时扫描间隔, 过小会增加数据库压力'),
  (19, 'alert.stationary-speed-kmh',              '静止告警判定速度(km/h)', '3', 'NUMBER', '告警',    1, '上报速度不高于该值视为静止, 连续静止时长达到规则阈值即告警'),
  (20, 'alert.cooldown-seconds',                  '告警冷却时长(秒)',     '300', 'NUMBER', '告警',     1, '告警恢复后该时长内再次命中同一规则不重复告警, 避免频繁抖动刷屏'),
  (21, 'alert.rule-cache-refresh-seconds',        '告警规则缓存刷新间隔(秒)', '60', 'NUMBER', '告警', 1, '告警规则内存缓存刷新间隔, 规则增删改时会立即失效重建');

-- ============================================================
-- 完
-- ============================================================
