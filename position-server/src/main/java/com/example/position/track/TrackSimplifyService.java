package com.example.position.track;

import com.example.position.service.ConfigService;
import com.example.position.vo.DeviceTrackPointVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 轨迹清洗服务：按调用方传参决定是否去噪、是否抽稀。
 * <p>
 * 与轨迹查询业务解耦，具体算法见 {@link TrackSimplifier}。
 * 参数不写在配置文件里，统一取配置管理表 sys_config（分组「轨迹回放」），
 * 每次清洗前实时读取，改配置即时生效、无需重启服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TrackSimplifyService {

    /** 配置键（sys_config.config_key） */
    private static final String KEY_TOLERANCE_METERS = "track.simplify.tolerance-meters";
    private static final String KEY_MIN_POINTS = "track.simplify.min-points";
    private static final String KEY_MAX_JUMP_SPEED_KMH = "track.simplify.max-jump-speed-kmh";
    private static final String KEY_MAX_JUMP_DISTANCE_METERS = "track.simplify.max-jump-distance-meters";
    private static final String KEY_MAX_ACCURACY_METERS = "track.simplify.max-accuracy-meters";
    private static final String KEY_DUPLICATE_DISTANCE_METERS = "track.simplify.duplicate-distance-meters";
    private static final String KEY_DUPLICATE_SECONDS = "track.simplify.duplicate-seconds";
    private static final String KEY_STATIONARY_SPEED_KMH = "track.simplify.stationary-speed-kmh";
    private static final String KEY_STATIONARY_RADIUS_METERS = "track.simplify.stationary-radius-meters";

    private final ConfigService configService;

    /**
     * 清洗轨迹点，异常时回退为原始轨迹，保证查询主流程不受影响。
     *
     * @param points   按时间升序的原始轨迹点
     * @param denoise  是否过滤异常点并压缩静止点
     * @param simplify 是否做 Douglas-Peucker 抽稀
     */
    public List<DeviceTrackPointVO> cleanse(List<DeviceTrackPointVO> points, boolean denoise, boolean simplify) {
        if (points == null || points.size() < 3 || (!denoise && !simplify)) {
            return points;
        }
        try {
            TrackSimplifyOptions options = loadOptions();
            List<DeviceTrackPointVO> result = points;
            if (denoise) {
                result = TrackSimplifier.denoise(result, options);
            }
            if (simplify) {
                result = TrackSimplifier.simplify(result, options);
            }
            if (log.isDebugEnabled()) {
                log.debug("轨迹清洗完成：原始 {} 点 → 输出 {} 点（denoise={}, simplify={}, tolerance={}m）",
                        points.size(), result.size(), denoise, simplify, options.getToleranceMeters());
            }
            return result;
        } catch (Exception e) {
            log.warn("轨迹清洗失败，返回原始轨迹 points={}: {}", points.size(), e.getMessage());
            return points;
        }
    }

    /** 实时读取配置管理表中的清洗参数，配置项缺失或停用时自动使用默认值 */
    private TrackSimplifyOptions loadOptions() {
        TrackSimplifyOptions options = new TrackSimplifyOptions();
        options.setToleranceMeters(configService.getDouble(KEY_TOLERANCE_METERS, options.getToleranceMeters()));
        options.setMinPoints(configService.getInt(KEY_MIN_POINTS, options.getMinPoints()));
        options.setMaxJumpSpeedKmh(configService.getDouble(KEY_MAX_JUMP_SPEED_KMH, options.getMaxJumpSpeedKmh()));
        options.setMaxJumpDistanceMeters(configService.getDouble(KEY_MAX_JUMP_DISTANCE_METERS,
                options.getMaxJumpDistanceMeters()));
        options.setMaxAccuracyMeters(configService.getDouble(KEY_MAX_ACCURACY_METERS,
                options.getMaxAccuracyMeters()));
        options.setDuplicateDistanceMeters(configService.getDouble(KEY_DUPLICATE_DISTANCE_METERS,
                options.getDuplicateDistanceMeters()));
        options.setDuplicateSeconds(configService.getInt(KEY_DUPLICATE_SECONDS, options.getDuplicateSeconds()));
        options.setStationarySpeedKmh(configService.getDouble(KEY_STATIONARY_SPEED_KMH,
                options.getStationarySpeedKmh()));
        options.setStationaryRadiusMeters(configService.getDouble(KEY_STATIONARY_RADIUS_METERS,
                options.getStationaryRadiusMeters()));
        return options;
    }
}
