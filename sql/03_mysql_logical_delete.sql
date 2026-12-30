-- ============================================================
-- 逻辑删除补齐脚本（适用于已初始化的旧库）
-- 说明：
--   1. 全库业务表统一增加 deleted 字段（0 正常 / 1 已删除），对应实体已标注 @TableLogic；
--   2. 新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本；
--   3. 唯一索引（账号、手机号、设备编号、角色标识、字典类型/值等）不区分 deleted，
--      业务层查重时已包含已逻辑删除记录并给出友好提示。
-- ============================================================

ALTER TABLE `alert_record`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `alert_rule`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `device_group`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `device_report`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `geofence`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_dict_data`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_dict_type`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_file`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_login_log`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_oper_log`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_permission`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_role`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_role_permission`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `sys_user_role`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';

ALTER TABLE `user_device`
  ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0否 1是';
