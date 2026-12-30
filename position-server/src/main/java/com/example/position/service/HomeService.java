package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.position.entity.AlertRecord;
import com.example.position.entity.Device;
import com.example.position.entity.DeviceReport;
import com.example.position.mapper.AlertRecordMapper;
import com.example.position.mapper.DeviceMapper;
import com.example.position.mapper.DeviceReportMapper;
import com.example.position.security.DataScope;
import com.example.position.vo.HomeStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 首页统计服务：设备总数、在线设备、今日上报、待处理告警
 * <p>数据隔离口径与设备/告警列表保持一致：超级管理员统计全量数据；普通用户设备类指标仅统计已绑定本人
 * （所有者或授权查看）的设备，待处理告警仅统计本人名下的告警记录。</p>
 */
@Service
@RequiredArgsConstructor
public class HomeService {

    private final DeviceMapper deviceMapper;
    private final DeviceReportMapper reportMapper;
    private final AlertRecordMapper alertRecordMapper;

    /** 首页统计概览 */
    public HomeStatsVO getStats(DataScope scope) {
        boolean restrict = scope != null && !scope.admin();
        Long userId = scope == null ? null : scope.userId();

        long deviceTotal = deviceMapper.selectCount(scopedDeviceQuery(restrict, userId));
        long onlineDevices = deviceMapper.selectCount(
                scopedDeviceQuery(restrict, userId).eq(Device::getStatus, 1));

        // 今日上报：按上报时间统计 [今日 00:00:00, 明日 00:00:00)
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime tomorrowStart = todayStart.plusDays(1);
        LambdaQueryWrapper<DeviceReport> reportWrapper = new LambdaQueryWrapper<DeviceReport>()
                .ge(DeviceReport::getReportTime, todayStart)
                .lt(DeviceReport::getReportTime, tomorrowStart);
        if (restrict) {
            reportWrapper.inSql(DeviceReport::getDeviceId,
                    "SELECT device_id FROM user_device WHERE user_id = " + userId + " AND deleted = 0");
        }
        long todayReports = reportMapper.selectCount(reportWrapper);

        LambdaQueryWrapper<AlertRecord> alertWrapper = new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getHandleStatus, 0);
        if (restrict) {
            alertWrapper.eq(AlertRecord::getUserId, userId);
        }
        long pendingAlerts = alertRecordMapper.selectCount(alertWrapper);

        HomeStatsVO vo = new HomeStatsVO();
        vo.setDeviceTotal(deviceTotal);
        vo.setOnlineDevices(onlineDevices);
        vo.setTodayReports(todayReports);
        vo.setPendingAlerts(pendingAlerts);
        return vo;
    }

    /** 按数据范围构造设备查询条件（普通用户仅已绑定设备） */
    private LambdaQueryWrapper<Device> scopedDeviceQuery(boolean restrict, Long userId) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (restrict) {
            wrapper.inSql(Device::getId,
                    "SELECT device_id FROM user_device WHERE user_id = " + userId + " AND deleted = 0");
        }
        return wrapper;
    }
}
