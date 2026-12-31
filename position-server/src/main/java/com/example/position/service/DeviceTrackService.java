package com.example.position.service;

import com.example.position.common.BusinessException;
import com.example.position.security.DataScope;
import com.example.position.track.TrackSimplifyService;
import com.example.position.vo.DeviceTrackPointVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备历史轨迹查询服务
 */
@Service
@RequiredArgsConstructor
public class DeviceTrackService {

    /** 单次查询最大时间跨度（天） */
    private static final long MAX_RANGE_DAYS = 31;

    private final DeviceService deviceService;
    private final TdengineTrackService tdengineTrackService;
    private final TrackSimplifyService trackSimplifyService;

    /**
     * 查询设备在指定时间段内的轨迹点（管理员任意设备，普通用户仅本人设备）。
     * 是否抽稀、是否去噪由调用方传参决定，清洗逻辑由 {@link TrackSimplifyService} 独立承担。
     */
    public List<DeviceTrackPointVO> getTrack(Long deviceId, LocalDateTime startTime, LocalDateTime endTime,
                                             boolean denoise, boolean simplify, DataScope scope) {
        deviceService.requireOwnedDevice(deviceId, scope);
        if (startTime == null || endTime == null) {
            throw new BusinessException("请选择开始时间和结束时间");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
        if (startTime.plusDays(MAX_RANGE_DAYS).isBefore(endTime)) {
            throw new BusinessException("查询时间跨度不能超过 " + MAX_RANGE_DAYS + " 天");
        }
        List<DeviceTrackPointVO> points = tdengineTrackService.queryTrack(deviceId, startTime, endTime);
        return trackSimplifyService.cleanse(points, denoise, simplify);
    }
}
