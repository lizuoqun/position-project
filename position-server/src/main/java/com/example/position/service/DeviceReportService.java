package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.alert.AlertEvaluateService;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.DeviceLocationPoint;
import com.example.position.dto.DeviceReportQuery;
import com.example.position.dto.DeviceReportRequest;
import com.example.position.entity.Device;
import com.example.position.entity.DeviceReport;
import com.example.position.mapper.DeviceMapper;
import com.example.position.mapper.DeviceReportMapper;
import com.example.position.security.DataScope;
import com.example.position.vo.DeviceReportPointVO;
import com.example.position.vo.DeviceReportVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 设备位置上报服务：模拟设备上报实时位置，入库并刷新设备最新位置快照
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceReportService {

    /** 允许的上报时间提前量（避免误填未来时间） */
    private static final long MAX_FUTURE_MINUTES = 5;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final DeviceReportMapper reportMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceService deviceService;
    private final TdengineTrackService tdengineTrackService;
    private final PositionPushService positionPushService;
    private final AlertEvaluateService alertEvaluateService;

    /**
     * 提交一次设备位置上报：
     * <ol>
     *     <li>校验设备存在且当前用户有写权限（管理员任意设备，普通用户仅本人设备）</li>
     *     <li>校验设备未停用、上报参数合法</li>
     *     <li>写入 device_report 上报记录，并同步写入 TDengine 轨迹库（失败降级不阻断）</li>
     *     <li>若本次上报不早于设备已有上报时间，则刷新 device 的经纬度、最后上报时间，并将设备置为在线</li>
     * </ol>
     */
    @Transactional(rollbackFor = Exception.class)
    public void submitReport(DeviceReportRequest req, DataScope scope) {
        Device device = deviceService.requireOwnedDevice(req.getDeviceId(), scope);
        if (device.getStatus() != null && device.getStatus() == 3) {
            throw new BusinessException("设备已停用，无法上报位置");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reportTime = req.getReportTime() == null ? now.withNano(0) : req.getReportTime();
        if (reportTime.isAfter(now.plusMinutes(MAX_FUTURE_MINUTES))) {
            throw new BusinessException("上报时间不能晚于当前时间");
        }

        BigDecimal lng = req.getLng().setScale(7, RoundingMode.HALF_UP);
        BigDecimal lat = req.getLat().setScale(7, RoundingMode.HALF_UP);
        BigDecimal altitude = scaleOrNull(req.getAltitude(), 2);
        BigDecimal speed = scaleOrNull(req.getSpeed(), 2);
        BigDecimal accuracy = scaleOrNull(req.getAccuracy(), 2);

        DeviceReport report = new DeviceReport();
        report.setDeviceId(device.getId());
        report.setDeviceNo(device.getDeviceNo());
        report.setLng(lng);
        report.setLat(lat);
        report.setAltitude(altitude);
        report.setSpeed(speed);
        report.setDirection(req.getDirection());
        report.setAccuracy(accuracy);
        report.setBattery(req.getBattery());
        report.setReportTime(reportTime);
        reportMapper.insert(report);

        // 同步写入 TDengine 时序库（失败仅记日志，不影响 MySQL 上报）
        tdengineTrackService.appendPoint(device, report);

        // 乱序/补报的历史数据不覆盖较新的设备快照
        boolean newer = device.getLastReportTime() == null || !reportTime.isBefore(device.getLastReportTime());
        if (newer) {
            deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                    .eq(Device::getId, device.getId())
                    .set(Device::getLastLng, lng)
                    .set(Device::getLastLat, lat)
                    .set(Device::getLastReportTime, reportTime)
                    .set(Device::getStatus, 1));
            // 模拟上报同步广播实时位置，便于单设备监控页面联调
            DeviceLocationPoint point = new DeviceLocationPoint();
            point.setTsMillis(reportTime.atZone(BUSINESS_ZONE).toInstant().toEpochMilli());
            point.setLng(lng);
            point.setLat(lat);
            point.setSpeed(speed);
            point.setDirection(req.getDirection());
            point.setAltitude(altitude);
            point.setAccuracy(accuracy);
            point.setBattery(req.getBattery());
            positionPushService.publish(device, point);
            // 告警评估（超速/低电量）：与 MQTT 上报链路保持一致，失败不影响本次上报
            try {
                alertEvaluateService.evaluate(device, point);
            } catch (Exception e) {
                log.warn("告警评估失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
            }
        }
    }

    /** 分页查询上报记录（管理员全部，普通用户仅本人绑定设备） */
    public PageResult<DeviceReportVO> pageReports(DeviceReportQuery query, DataScope scope) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        String keyword = query.getKeyword() == null ? null : query.getKeyword().trim();
        LambdaQueryWrapper<DeviceReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(keyword), DeviceReport::getDeviceNo, keyword)
                .eq(query.getDeviceId() != null, DeviceReport::getDeviceId, query.getDeviceId())
                .ge(query.getStartTime() != null, DeviceReport::getReportTime, query.getStartTime())
                .le(query.getEndTime() != null, DeviceReport::getReportTime, query.getEndTime());
        if (scope != null && !scope.admin()) {
            wrapper.inSql(DeviceReport::getDeviceId,
                    "SELECT device_id FROM user_device WHERE user_id = " + scope.userId() + " AND deleted = 0");
        }
        wrapper.orderByDesc(DeviceReport::getReportTime).orderByDesc(DeviceReport::getId);

        Page<DeviceReport> page = reportMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<DeviceReport> records = page.getRecords();
        Set<Long> deviceIds = records.stream().map(DeviceReport::getDeviceId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> deviceNames = deviceIds.isEmpty() ? Map.of()
                : deviceMapper.selectBatchIds(deviceIds).stream()
                .filter(d -> d.getDeviceName() != null)
                .collect(Collectors.toMap(Device::getId, Device::getDeviceName));

        return new PageResult<>(
                records.stream().map(r -> toVO(r, deviceNames.get(r.getDeviceId()))).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /**
     * 分页查询上报点位（数据源：TDengine 轨迹库，包含 MQTT 与手动模拟上报的全部点位）。
     * 管理员查看全部设备，普通用户仅查看已绑定到本人的设备。
     */
    public PageResult<DeviceReportPointVO> pageReportPoints(DeviceReportQuery query, DataScope scope) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());
        String keyword = query.getKeyword() == null ? null : query.getKeyword().trim();

        List<Device> scopedDevices = null;
        List<String> scopeDeviceNos = null;
        if (scope != null && !scope.admin()) {
            scopedDevices = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                    .select(Device::getId, Device::getDeviceNo, Device::getDeviceName)
                    .inSql(Device::getId,
                            "SELECT device_id FROM user_device WHERE user_id = "
                                    + scope.userId() + " AND deleted = 0"));
            scopeDeviceNos = scopedDevices.stream()
                    .map(Device::getDeviceNo)
                    .filter(StringUtils::hasText)
                    .toList();
            if (scopeDeviceNos.isEmpty()) {
                return new PageResult<>(List.of(), 0L, pageNum, pageSize);
            }
        }

        long total = tdengineTrackService.countPoints(
                scopeDeviceNos, keyword, query.getStartTime(), query.getEndTime());
        long offset = (pageNum - 1) * pageSize;
        if (total == 0 || offset >= total) {
            return new PageResult<>(List.of(), total, pageNum, pageSize);
        }

        List<DeviceReportPointVO> records = tdengineTrackService.queryPointPage(
                scopeDeviceNos, keyword, query.getStartTime(), query.getEndTime(), offset, pageSize);
        if (!records.isEmpty()) {
            Set<String> deviceNos = records.stream()
                    .map(DeviceReportPointVO::getDeviceNo)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.toSet());
            Map<String, String> names = loadDeviceNames(scopedDevices, deviceNos);
            records.forEach(point -> point.setDeviceName(
                    names.get(point.getDeviceNo())));
        }
        return new PageResult<>(records, total, pageNum, pageSize);
    }

    private Map<String, String> loadDeviceNames(List<Device> scopedDevices, Set<String> deviceNos) {
        if (deviceNos.isEmpty()) {
            return Map.of();
        }
        List<Device> devices = scopedDevices != null
                ? scopedDevices.stream().filter(d -> deviceNos.contains(d.getDeviceNo())).toList()
                : deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .select(Device::getDeviceNo, Device::getDeviceName)
                .in(Device::getDeviceNo, deviceNos));
        return devices.stream()
                .filter(d -> d.getDeviceName() != null)
                .collect(Collectors.toMap(Device::getDeviceNo, Device::getDeviceName, (a, b) -> a));
    }

    private DeviceReportVO toVO(DeviceReport report, String deviceName) {
        DeviceReportVO vo = new DeviceReportVO();
        vo.setId(report.getId());
        vo.setDeviceId(report.getDeviceId());
        vo.setDeviceNo(report.getDeviceNo());
        vo.setDeviceName(deviceName);
        vo.setLng(report.getLng());
        vo.setLat(report.getLat());
        vo.setAltitude(report.getAltitude());
        vo.setSpeed(report.getSpeed());
        vo.setDirection(report.getDirection());
        vo.setAccuracy(report.getAccuracy());
        vo.setBattery(report.getBattery());
        vo.setReportTime(report.getReportTime());
        vo.setCreatedAt(report.getCreatedAt());
        return vo;
    }

    private BigDecimal scaleOrNull(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
