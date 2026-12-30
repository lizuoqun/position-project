-- ============================================================
-- RBAC 接口级鉴权（permCode）权限种子与角色授权迁移脚本
-- 说明：
--   1. 扩展 sys_permission 目录/菜单/按钮权限树，并补齐接口级权限标识（perm_code）；
--   2. 兼容旧库已有的 1~11 号预置权限：INSERT IGNORE 补新增节点，再修正旧节点类型/标识/路径；
--   3. 为超级管理员（role_id=1）补齐全部权限，为普通用户（role_id=2）默认授予业务功能权限；
--   4. 可重复执行（幂等）；新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

INSERT IGNORE INTO `sys_permission` (`id`, `parent_id`, `perm_name`, `perm_type`, `perm_code`, `path`, `icon`, `sort`) VALUES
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

-- 修正旧库预置节点（原目录/菜单缺少权限标识）
UPDATE `sys_permission` SET `perm_name` = '实时监控', `perm_type` = 2, `perm_code` = 'monitor:view',
  `path` = '/monitor', `icon` = 'Location', `sort` = 1
  WHERE `id` = 1 AND (`perm_code` IS NULL OR `perm_code` = '');
UPDATE `sys_permission` SET `perm_name` = '轨迹回放', `perm_type` = 2, `perm_code` = 'track:view',
  `path` = '/track', `icon` = 'Route', `sort` = 2
  WHERE `id` = 7 AND (`perm_code` IS NULL OR `perm_code` = '');
UPDATE `sys_permission` SET `perm_name` = '操作日志', `parent_id` = 18, `path` = '/oper-log',
  `icon` = 'Notebook', `sort` = 2
  WHERE `id` = 11 AND `perm_code` = 'sys:operlog';
UPDATE `sys_permission` SET `icon` = 'Cpu', `sort` = 3 WHERE `id` = 2 AND `perm_code` IS NULL;
UPDATE `sys_permission` SET `icon` = 'Setting', `sort` = 8 WHERE `id` = 8 AND `perm_code` IS NULL;
UPDATE `sys_permission` SET `icon` = 'User' WHERE `id` = 9 AND `perm_code` = 'sys:user' AND (`icon` IS NULL OR `icon` = '');
UPDATE `sys_permission` SET `icon` = 'UserFilled' WHERE `id` = 10 AND `perm_code` = 'sys:role' AND (`icon` IS NULL OR `icon` = '');

-- 超级管理员拥有全部权限（含历史逻辑删除的授权恢复为正常）
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`, `deleted`)
  SELECT 1, `id`, 0 FROM `sys_permission` WHERE `deleted` = 0
  ON DUPLICATE KEY UPDATE `deleted` = 0;

-- 普通用户默认业务权限
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`, `deleted`)
  SELECT 2, `id`, 0 FROM `sys_permission`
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
  )
  ON DUPLICATE KEY UPDATE `deleted` = 0;
