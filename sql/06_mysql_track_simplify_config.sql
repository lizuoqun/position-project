-- ============================================================
-- 轨迹抽稀 / 去噪参数配置补齐脚本（适用于已初始化的旧库）
-- 说明：
--   1. 轨迹清洗参数统一存 sys_config，代码侧通过 ConfigService 按配置键读取；
--   2. 配置项为内置配置(is_system=1)：配置键不可改、不可删，但可在「配置管理」页面实时改值，改完即时生效无需重启；
--   3. 脚本可重复执行（INSERT IGNORE + uk_config_key 唯一约束去重），不指定主键 ID，避免与已有配置的 ID 冲突；
--   4. 新库直接执行 01_mysql_business.sql 即可，无需重复执行本脚本；
--   5. 未执行本脚本也不影响功能，代码会自动回退到内置默认值。
-- ============================================================

SET NAMES utf8mb4;

USE `position_platform`;

INSERT IGNORE INTO `sys_config`
  (`config_key`, `config_name`, `config_value`, `value_type`, `config_group`, `is_system`, `remark`) VALUES
  ('track.simplify.tolerance-meters',        '抽稀垂距容差(米)',       '5',   'NUMBER', '轨迹回放', 1, 'Douglas-Peucker 抽稀容差, 越大保留点越少(建议 3-10)'),
  ('track.simplify.min-points',              '抽稀最少点数',           '200', 'NUMBER', '轨迹回放', 1, '轨迹点数量不超过该值时不做抽稀'),
  ('track.simplify.max-jump-speed-kmh',      '漂移判定速度上限(km/h)', '200', 'NUMBER', '轨迹回放', 1, '相邻点推算速度超过该值且位移超限时判定为 GPS 漂移点并剔除'),
  ('track.simplify.max-jump-distance-meters', '漂移判定最小位移(米)',  '200', 'NUMBER', '轨迹回放', 1, '位移小于该值时不按漂移处理, 避免误删正常点'),
  ('track.simplify.max-accuracy-meters',     '定位精度上限(米)',       '50',  'NUMBER', '轨迹回放', 1, '定位精度差于该值的点将被剔除'),
  ('track.simplify.duplicate-distance-meters', '重复点判定距离(米)',   '1',   'NUMBER', '轨迹回放', 1, '与上一点距离小于该值且在时间窗口内视为重复上报'),
  ('track.simplify.duplicate-seconds',       '重复点判定时间窗口(秒)', '60',  'NUMBER', '轨迹回放', 1, '与重复点判定距离配合使用'),
  ('track.simplify.stationary-speed-kmh',    '静止判定速度(km/h)',     '3',   'NUMBER', '轨迹回放', 1, '速度低于该值且停留在簇半径内的连续点仅保留首末'),
  ('track.simplify.stationary-radius-meters', '静止点簇半径(米)',      '20',  'NUMBER', '轨迹回放', 1, '判定为同一静止点簇的空间半径');
