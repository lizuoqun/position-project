package com.example.position.alert;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.position.dto.DeviceLocationPoint;
import com.example.position.entity.AlertRecord;
import com.example.position.entity.AlertRule;
import com.example.position.entity.Device;
import com.example.position.mapper.AlertRecordMapper;
import com.example.position.mapper.DeviceMapper;
import com.example.position.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 告警评估服务：按设备所属用户启用中的规则判定是否触发告警。
 * <p>
 * 已实现四类规则：
 * <ul>
 *   <li>设备离线（alert_type=1）：由 {@link #scanOfflineAlerts()} 定时扫描，超过阈值时长未上报即告警，阈值为分钟</li>
 *   <li>超速（alert_type=2）：最新点速度 &gt; 阈值(km/h)</li>
 *   <li>静止超时（alert_type=4）：速度持续低于静止判定速度且累计静止时长达到阈值(分钟)</li>
 *   <li>低电量（alert_type=5）：最新点电量 &lt; 阈值(%)</li>
 * </ul>
 * 去重与恢复：命中且此前未告警 → 写一条告警记录并标记进行中；持续命中 → 不重复写；
 * 条件解除 → 清除状态并把该条记录的恢复时间回填为解除时的上报时间（离线告警在设备重新上报时恢复）。
 * 越界（alert_type=3）暂未实现，命中后直接跳过。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertEvaluateService {

    private static final int TYPE_OFFLINE = 1;
    private static final int TYPE_SPEEDING = 2;
    private static final int TYPE_STATIONARY = 4;
    private static final int TYPE_LOW_BATTERY = 5;

    private static final String KEY_STATIONARY_SPEED_KMH = "alert.stationary-speed-kmh";
    private static final double DEFAULT_STATIONARY_SPEED_KMH = 3;
    private static final String KEY_OFFLINE_SCAN_SECONDS = "alert.offline-scan-seconds";
    private static final int DEFAULT_OFFLINE_SCAN_SECONDS = 60;
    private static final int MIN_OFFLINE_SCAN_SECONDS = 10;

    private static final BigDecimal MILLIS_PER_MINUTE = BigDecimal.valueOf(60_000L);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AlertRuleCache ruleCache;
    private final AlertStateService alertStateService;
    private final AlertRecordMapper recordMapper;
    private final DeviceMapper deviceMapper;
    private final ConfigService configService;

    /** 上次离线扫描时间戳（毫秒），用于按配置间隔控制扫描频率 */
    private volatile long lastOfflineScanAt = 0L;

    /**
     * 评估单设备最新位置点（上报链路调用）。
     * <p>单条规则判定异常只记录日志，不影响位置落库主流程。</p>
     */
    public void evaluate(Device device, DeviceLocationPoint latest) {
        if (device == null || device.getId() == null || latest == null) {
            return;
        }
        List<AlertRule> rules = ruleCache.matchRules(device);
        for (AlertRule rule : rules) {
            try {
                evaluateRule(rule, device, latest);
            } catch (Exception e) {
                log.warn("告警判定失败 ruleId={}, deviceNo={}: {}", rule.getId(), device.getDeviceNo(), e.getMessage());
            }
        }
    }

    /**
     * 设备离线告警扫描：定时遍历有归属且有上报记录的设备，
     * 未上报时长达到规则阈值即写告警记录；设备重新上报后由上报链路回填恢复时间。
     */
    @Scheduled(fixedDelay = 10_000, initialDelay = 30_000)
    public void scanOfflineAlerts() {
        long now = System.currentTimeMillis();
        int intervalSeconds = Math.max(
                configService.getInt(KEY_OFFLINE_SCAN_SECONDS, DEFAULT_OFFLINE_SCAN_SECONDS),
                MIN_OFFLINE_SCAN_SECONDS);
        if (now - lastOfflineScanAt < intervalSeconds * 1000L) {
            return;
        }
        lastOfflineScanAt = now;
        LocalDateTime nowTime = LocalDateTime.now();
        List<Device> devices = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .isNotNull(Device::getOwnerId)
                .isNotNull(Device::getLastReportTime)
                .ne(Device::getStatus, 3));
        for (Device device : devices) {
            try {
                evaluateOffline(device, nowTime);
            } catch (Exception e) {
                log.warn("离线告警判定失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------
    // 规则判定
    // ------------------------------------------------------------------

    private void evaluateRule(AlertRule rule, Device device, DeviceLocationPoint latest) {
        Integer alertType = rule.getAlertType();
        BigDecimal threshold = rule.getThreshold();
        if (alertType == null) {
            return;
        }
        if (alertType == TYPE_OFFLINE) {
            // 设备有上报即视为已恢复在线，若此前告警则回填恢复时间
            applyResult(rule, device, latest.getLng(), latest.getLat(),
                    toLocalDateTime(latest.getTsMillis()), false, null);
            return;
        }
        if (threshold == null) {
            return;
        }
        if (alertType == TYPE_SPEEDING) {
            if (latest.getSpeed() == null) {
                // 无速度数据时不判定，避免把缺数据误判成未超速而错误恢复
                return;
            }
            boolean hit = latest.getSpeed().compareTo(threshold) > 0;
            String content = hit ? String.format("超速告警：当前速度 %s km/h，超过阈值 %s km/h",
                    plain(latest.getSpeed()), plain(threshold)) : null;
            applyResult(rule, device, latest.getLng(), latest.getLat(),
                    toLocalDateTime(latest.getTsMillis()), hit, content);
            return;
        }
        if (alertType == TYPE_LOW_BATTERY) {
            if (latest.getBattery() == null) {
                return;
            }
            boolean hit = BigDecimal.valueOf(latest.getBattery()).compareTo(threshold) < 0;
            String content = hit ? String.format("低电量告警：当前电量 %d%%，低于阈值 %s%%",
                    latest.getBattery(), plain(threshold)) : null;
            applyResult(rule, device, latest.getLng(), latest.getLat(),
                    toLocalDateTime(latest.getTsMillis()), hit, content);
            return;
        }
        if (alertType == TYPE_STATIONARY) {
            evaluateStationary(rule, device, latest, threshold);
        }
        // 其余告警类型（越界等）暂未实现
    }

    /** 静止超时：速度低于静止判定速度的时间累计达到阈值即告警，恢复移动后自动恢复 */
    private void evaluateStationary(AlertRule rule, Device device, DeviceLocationPoint latest, BigDecimal threshold) {
        BigDecimal speed = latest.getSpeed();
        if (speed == null) {
            return;
        }
        double stillSpeedKmh = configService.getDouble(KEY_STATIONARY_SPEED_KMH, DEFAULT_STATIONARY_SPEED_KMH);
        if (speed.doubleValue() > stillSpeedKmh) {
            alertStateService.clearStill(device.getId());
            applyResult(rule, device, latest.getLng(), latest.getLat(),
                    toLocalDateTime(latest.getTsMillis()), false, null);
            return;
        }
        long stillSince = alertStateService.markStill(device.getId(), latest.getTsMillis());
        long stillMillis = latest.getTsMillis() - stillSince;
        boolean hit = BigDecimal.valueOf(stillMillis).compareTo(threshold.multiply(MILLIS_PER_MINUTE)) >= 0;
        String content = hit ? String.format("静止超时告警：设备已连续静止 %d 分钟，超过阈值 %s 分钟",
                stillMillis / 60_000L, plain(threshold)) : null;
        applyResult(rule, device, latest.getLng(), latest.getLat(),
                toLocalDateTime(latest.getTsMillis()), hit, content);
    }

    /** 离线判定：设备未上报时长达到阈值即告警（阈值单位分钟） */
    private void evaluateOffline(Device device, LocalDateTime nowTime) {
        List<AlertRule> rules = ruleCache.matchRules(device);
        for (AlertRule rule : rules) {
            if (rule.getAlertType() == null || rule.getAlertType() != TYPE_OFFLINE || rule.getThreshold() == null) {
                continue;
            }
            try {
                long silentMillis = Duration.between(device.getLastReportTime(), nowTime).toMillis();
                boolean hit = BigDecimal.valueOf(silentMillis)
                        .compareTo(rule.getThreshold().multiply(MILLIS_PER_MINUTE)) >= 0;
                if (!hit) {
                    continue;
                }
                String content = String.format("离线告警：设备已 %d 分钟未上报（最后上报 %s），超过阈值 %s 分钟",
                        silentMillis / 60_000L, device.getLastReportTime().format(TIME_FORMATTER),
                        plain(rule.getThreshold()));
                applyResult(rule, device, device.getLastLng(), device.getLastLat(), nowTime, true, content);
            } catch (Exception e) {
                log.warn("离线告警判定失败 ruleId={}, deviceNo={}: {}",
                        rule.getId(), device.getDeviceNo(), e.getMessage());
            }
        }
    }

    /** 统一处理判定结果：命中且未告警则记录，条件解除则回填恢复时间 */
    private void applyResult(AlertRule rule, Device device, BigDecimal lng, BigDecimal lat,
                             LocalDateTime alertTime, boolean hit, String content) {
        Long ruleId = rule.getId();
        Long deviceId = device.getId();
        String activeRecordId = alertStateService.activeRecordId(ruleId, deviceId);
        if (hit) {
            if (activeRecordId != null || alertStateService.inCooldown(ruleId, deviceId)) {
                return;
            }
            AlertRecord record = buildRecord(rule, device, lng, lat, alertTime, content);
            recordMapper.insert(record);
            alertStateService.markActive(ruleId, deviceId, record.getId());
            log.info("触发告警 ruleId={}, ruleName={}, deviceNo={}, content={}",
                    ruleId, rule.getRuleName(), device.getDeviceNo(), content);
            return;
        }
        if (activeRecordId != null) {
            alertStateService.markRecovered(ruleId, deviceId);
            markRecovered(activeRecordId, alertTime);
        }
    }

    private AlertRecord buildRecord(AlertRule rule, Device device, BigDecimal lng, BigDecimal lat,
                                    LocalDateTime alertTime, String content) {
        AlertRecord record = new AlertRecord();
        record.setRuleId(rule.getId());
        record.setUserId(rule.getUserId() != null ? rule.getUserId() : device.getOwnerId());
        record.setDeviceId(device.getId());
        record.setDeviceNo(device.getDeviceNo());
        record.setAlertType(rule.getAlertType());
        record.setAlertContent(content);
        record.setLng(lng);
        record.setLat(lat);
        record.setHandleStatus(0);
        record.setAlertTime(alertTime);
        return record;
    }

    /** 回填告警恢复时间（仅首次恢复生效，已回填过的不覆盖） */
    private void markRecovered(String recordId, LocalDateTime recoverTime) {
        long id;
        try {
            id = Long.parseLong(recordId);
        } catch (NumberFormatException e) {
            log.warn("告警状态中的记录ID非法 recordId={}", recordId);
            return;
        }
        int updated = recordMapper.update(null, new LambdaUpdateWrapper<AlertRecord>()
                .eq(AlertRecord::getId, id)
                .isNull(AlertRecord::getRecoverTime)
                .set(AlertRecord::getRecoverTime, recoverTime));
        if (updated > 0) {
            log.info("告警已恢复 recordId={}, recoverTime={}", id, recoverTime);
        }
    }

    private LocalDateTime toLocalDateTime(long tsMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(tsMillis), BUSINESS_ZONE);
    }

    /** 去掉无意义的小数零，避免告警内容出现 60.00 这类写法 */
    private String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
