package com.example.position.track;

import lombok.Data;

/**
 * 轨迹抽稀 / 去噪参数。
 * <p>
 * 取值来自配置管理表 sys_config（分组「轨迹回放」），由 {@link TrackSimplifyService} 在每次清洗前读取，
 * 因此修改配置后即时生效、无需重启服务。字段初始值即缺省值：配置项不存在、被停用或值非法时回退到默认值。
 */
@Data
public class TrackSimplifyOptions {

    /** 抽稀垂距容差（米），越大保留的点越少 */
    private double toleranceMeters = 5d;

    /** 轨迹点数量不超过该值时跳过抽稀，避免无意义计算 */
    private int minPoints = 200;

    /** 跳变判定速度上限（km/h），超过即视为 GPS 漂移点 */
    private double maxJumpSpeedKmh = 200d;

    /** 跳变判定的最小位移（米），短距离抖动不按漂移处理 */
    private double maxJumpDistanceMeters = 200d;

    /** 定位精度上限（米），超过则丢弃该点 */
    private double maxAccuracyMeters = 50d;

    /** 重复点判定距离（米） */
    private double duplicateDistanceMeters = 1d;

    /** 重复点判定时间窗口（秒），跨度超过窗口的同位置点不视为重复 */
    private int duplicateSeconds = 60;

    /** 静止判定速度（km/h） */
    private double stationarySpeedKmh = 3d;

    /** 静止点簇半径（米），簇内仅保留首末两点 */
    private double stationaryRadiusMeters = 20d;
}
