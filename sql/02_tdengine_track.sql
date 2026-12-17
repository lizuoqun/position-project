-- ============================================================
-- 设备位置上报与实时监控平台 —— TDengine 时序库建表脚本
-- 版本: v0.1  日期: 2026-12-17
-- 说明: 存储设备上报的海量轨迹点, 按设备+时间范围查询
-- 环境: TDengine 3.x (3.0+)
-- 注意: 设备为 WGS84 坐标, 不转换
-- ============================================================

-- ------------------------------------------------------------
-- 一、数据库
--   KEEP 365        : 数据保留 365 天(请按实际需求调整)
--   DURATION 1d     : 每个数据文件覆盖 1 天
--   VGROUPS 2       : 虚拟组数量, 按数据量和并发调整
--   PRECISION 'ms'  : 时间戳精度毫秒(与上报 timestamp 一致)
-- ------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS `position_ts`
  KEEP 365
  DURATION 1d
  VGROUPS 2
  PRECISION 'ms';

USE `position_ts`;

-- ------------------------------------------------------------
-- 二、超级表(Stable): device_track
--   一种设备类型一张超级表, 每台设备自动建一张子表
--   TAGS 是设备的静态属性, 子表继承
-- ------------------------------------------------------------
CREATE STABLE IF NOT EXISTS `device_track` (
  `ts`        TIMESTAMP,        -- 上报时间(主时间戳), 来自设备 timestamp 字段
  `lng`       DOUBLE,           -- 经度 WGS84
  `lat`       DOUBLE,           -- 纬度 WGS84
  `speed`     DOUBLE,           -- 速度 km/h
  `direction` SMALLINT,         -- 方向角 0-360
  `altitude`  DOUBLE,           -- 海拔(米, 可选)
  `accuracy`  DOUBLE            -- 定位精度(米, 可选)
) TAGS (
  `device_no` VARCHAR(64),      -- 设备编号, 与 MySQL device.device_no 对应
  `user_id`   BIGINT            -- 所属用户ID(便于按用户查询, 冗余)
);

-- ------------------------------------------------------------
-- 三、子表(Child Table)
--   每台设备一张子表, 由接入服务在设备注册/首次上报时动态创建
--   语法: CREATE TABLE [子表名] USING [超级表] TAGS (标签值...)
-- ------------------------------------------------------------

-- 示例: 为设备 DEV001 建子表(子表名用 t_ + 设备编号, 需规范化特殊字符)
CREATE TABLE IF NOT EXISTS `t_DEV001` USING `device_track`
  TAGS ('DEV001', 1);

CREATE TABLE IF NOT EXISTS `t_DEV002` USING `device_track`
  TAGS ('DEV002', 1);

-- 实际由应用动态生成, Java 示例:
--   String sql = String.format(
--     "CREATE TABLE IF NOT EXISTS `t_%s` USING `device_track` TAGS ('%s', %d)",
--     deviceNo, deviceNo, userId);

-- ------------------------------------------------------------
-- 四、常用查询示例
-- ------------------------------------------------------------

-- 4.1 查询某设备某时间段的轨迹(用于地图绘制)
SELECT ts, lng, lat, speed, direction
FROM `t_DEV001`
WHERE ts >= '2026-12-17 00:00:00.000' AND ts < '2026-12-18 00:00:00.000'
ORDER BY ts ASC;

-- 4.2 查询某用户全部设备的轨迹(通过超级表 + 标签过滤)
SELECT ts, lng, lat, device_no
FROM `position_ts`.`device_track`
WHERE user_id = 1
  AND ts >= NOW - 1h
ORDER BY ts ASC;

-- 4.3 每台设备最后一条位置(可用于批量核对, 但实时最新位置以 Redis 为准)
SELECT LAST(ts), LAST(lng), LAST(lat), device_no
FROM `position_ts`.`device_track`
GROUP BY device_no;

-- 4.4 轨迹降采样(点数过多时抽稀, 每 10 秒取一点, 前端绘制优化)
SELECT ts, lng, lat
FROM `t_DEV001`
WHERE ts >= NOW - 1d
INTERVAL(10s);

-- ------------------------------------------------------------
-- 五、写入说明
--   消费服务批量写入, 示例:
--   INSERT INTO t_DEV001 VALUES
--     ('2026-12-17 09:00:00.000', 116.397428, 39.90923, 36.5, 90, 45.2, 5.0)
--     ('2026-12-17 09:00:05.000', 116.397980, 39.90980, 38.0, 92, 45.5, 4.8);
--   建议: 每批 100~1000 行, 用 stmt/参数化批量写, 避免单条写入
--   乱序: TDengine 按 ts 自动排序, 但上报乱序不宜超过 reconfig 的乱序窗口
-- ------------------------------------------------------------

-- ============================================================
-- 完
-- ============================================================
