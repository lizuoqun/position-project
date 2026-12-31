package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.position.alert.AlertEvaluateService;
import com.example.position.config.IngestProperties;
import com.example.position.dto.DeviceLocationPoint;
import com.example.position.dto.MqttLocationPayload;
import com.example.position.entity.Device;
import com.example.position.mapper.DeviceMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 设备位置批量消费服务：解析 MQTT 报文 → 校验设备与 Token → 写入 TDengine 轨迹、Redis 最新位置/在线状态、MySQL 设备快照。
 *
 * <p>校验规则：设备必须存在且未删除；{@code token} 必须与 {@code device.mqtt_token} 一致；
 * 设备状态为停用（3）时拒绝；坐标系仅支持 WGS84；经纬度/速度/方向/电量/精度范围合法；
 * 上报时间戳（毫秒）不能超前（默认 5 分钟）也不能过旧（默认 24 小时）。
 * 非法报文记录日志后丢弃，不阻塞 Kafka 分区；所有合法消息均写入 TDengine（轨迹回放数据源），
 * 高频 MQTT 位置不写 {@code device_report}，避免关系库膨胀。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceLocationService {

    public static final String LATEST_KEY_PREFIX = "device:latest:";
    public static final String ONLINE_KEY_PREFIX = "device:online:";
    private static final String OFFLINE_TIMEOUT_CONFIG_KEY = "device.offline-timeout-seconds";
    private static final int DEFAULT_OFFLINE_TIMEOUT_SECONDS = 300;
    private static final Pattern DEVICE_NO_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final BigDecimal LNG_MIN = new BigDecimal("-180");
    private static final BigDecimal LNG_MAX = new BigDecimal("180");
    private static final BigDecimal LAT_MIN = new BigDecimal("-90");
    private static final BigDecimal LAT_MAX = new BigDecimal("90");
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final DeviceMapper deviceMapper;
    private final TdengineTrackService tdengineTrackService;
    private final PositionPushService positionPushService;
    private final AlertEvaluateService alertEvaluateService;
    private final StringRedisTemplate stringRedisTemplate;
    private final ConfigService configService;
    private final IngestProperties ingestProperties;
    private final ObjectMapper objectMapper;

    private final AtomicLong totalReceived = new AtomicLong();
    private final AtomicLong totalAccepted = new AtomicLong();
    private final AtomicLong totalRejected = new AtomicLong();
    private final AtomicLong lastStatsLogAt = new AtomicLong();

    /**
     * 批量消费 Kafka 位置消息（单条异常不阻断同批其他消息）
     */
    public void ingestBatch(List<ConsumerRecord<String, String>> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        totalReceived.addAndGet(records.size());

        // 1. 解析 JSON 与基础字段（设备编号格式、消息 Key 一致性）
        List<Candidate> candidates = new ArrayList<>();
        for (ConsumerRecord<String, String> record : records) {
            MqttLocationPayload payload;
            try {
                if (!StringUtils.hasText(record.value())) {
                    reject(record, "报文为空");
                    continue;
                }
                payload = objectMapper.readValue(record.value(), MqttLocationPayload.class);
                if (payload == null) {
                    reject(record, "报文不是 JSON 对象");
                    continue;
                }
            } catch (Exception e) {
                reject(record, "JSON 解析失败: " + e.getMessage());
                continue;
            }
            String deviceNo = payload.getDeviceNo();
            if (!StringUtils.hasText(deviceNo) || !DEVICE_NO_PATTERN.matcher(deviceNo).matches()) {
                reject(record, "设备编号非法");
                continue;
            }
            if (StringUtils.hasText(record.key()) && !record.key().equals(deviceNo)) {
                reject(record, "消息 Key 与设备编号不一致");
                continue;
            }
            candidates.add(new Candidate(record, payload));
        }
        if (candidates.isEmpty()) {
            maybeLogStats();
            return;
        }

        // 2. 批量查询设备（逻辑删除的设备由 MyBatis-Plus 自动过滤）
        Set<String> deviceNos = candidates.stream()
                .map(c -> c.payload.getDeviceNo())
                .collect(Collectors.toSet());
        Map<String, Device> deviceMap = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                        .in(Device::getDeviceNo, deviceNos))
                .stream()
                .collect(Collectors.toMap(Device::getDeviceNo, d -> d, (a, b) -> a));
        // 保证设备编号查询不到时也能逐条给出明确原因

        // 3. 逐条校验并分组
        long nowMs = System.currentTimeMillis();
        Map<Long, DeviceBucket> buckets = new LinkedHashMap<>();
        for (Candidate candidate : candidates) {
            MqttLocationPayload payload = candidate.payload;
            Device device = deviceMap.get(payload.getDeviceNo());
            if (device == null) {
                reject(candidate.record, "设备不存在或已删除");
                continue;
            }
            String error = validate(payload, device, nowMs);
            if (error != null) {
                reject(candidate.record, error);
                continue;
            }
            DeviceLocationPoint point = buildPoint(payload);
            buckets.computeIfAbsent(device.getId(), k -> new DeviceBucket(device))
                    .points.add(point);
            totalAccepted.incrementAndGet();
        }

        // 4. 按设备写入 TDengine / MySQL 快照 / Redis
        if (!buckets.isEmpty()) {
            int timeoutSeconds = configService.getInt(OFFLINE_TIMEOUT_CONFIG_KEY, DEFAULT_OFFLINE_TIMEOUT_SECONDS);
            long onlineTtlSeconds = Math.max(timeoutSeconds, 1);
            for (DeviceBucket bucket : buckets.values()) {
                processDevice(bucket.device, bucket.points, onlineTtlSeconds);
            }
        }
        maybeLogStats();
    }

    /** 校验单条报文（设备存在性已在外部校验），返回 null 表示通过 */
    private String validate(MqttLocationPayload payload, Device device, long nowMs) {
        String expectedToken = device.getMqttToken();
        if (!StringUtils.hasText(payload.getToken())) {
            return "缺少鉴权 Token";
        }
        if (!StringUtils.hasText(expectedToken)
                || !MessageDigest.isEqual(expectedToken.getBytes(StandardCharsets.UTF_8),
                payload.getToken().getBytes(StandardCharsets.UTF_8))) {
            return "Token 鉴权失败";
        }
        if (device.getStatus() != null && device.getStatus() == 3) {
            return "设备已停用";
        }
        if (payload.getLng() == null || payload.getLat() == null) {
            return "缺少经纬度";
        }
        if (payload.getLng().compareTo(LNG_MIN) < 0 || payload.getLng().compareTo(LNG_MAX) > 0
                || payload.getLat().compareTo(LAT_MIN) < 0 || payload.getLat().compareTo(LAT_MAX) > 0) {
            return "经纬度超出范围";
        }
        if (StringUtils.hasText(payload.getCoordType())
                && !"WGS84".equalsIgnoreCase(payload.getCoordType().trim())) {
            return "不支持的坐标系: " + payload.getCoordType();
        }
        if (payload.getSpeed() != null && payload.getSpeed().signum() < 0) {
            return "速度不能为负数";
        }
        if (payload.getDirection() != null
                && (payload.getDirection() < 0 || payload.getDirection() > 360)) {
            return "方向角超出范围";
        }
        if (payload.getAccuracy() != null && payload.getAccuracy().signum() < 0) {
            return "定位精度不能为负数";
        }
        if (payload.getBattery() != null && (payload.getBattery() < 0 || payload.getBattery() > 100)) {
            return "电量超出范围";
        }
        if (payload.getTimestamp() == null || payload.getTimestamp() <= 0) {
            return "缺少合法的上报时间戳";
        }
        long timestamp = payload.getTimestamp();
        if (timestamp > nowMs + ingestProperties.getMaxFutureMinutes() * 60_000L) {
            return "上报时间超前（超过 " + ingestProperties.getMaxFutureMinutes() + " 分钟）";
        }
        if (timestamp < nowMs - ingestProperties.getMaxPastHours() * 3_600_000L) {
            return "上报时间过早（超过 " + ingestProperties.getMaxPastHours() + " 小时）";
        }
        return null;
    }

    private DeviceLocationPoint buildPoint(MqttLocationPayload payload) {
        DeviceLocationPoint point = new DeviceLocationPoint();
        point.setTsMillis(payload.getTimestamp());
        point.setLng(payload.getLng().setScale(7, RoundingMode.HALF_UP));
        point.setLat(payload.getLat().setScale(7, RoundingMode.HALF_UP));
        point.setSpeed(scaleOrNull(payload.getSpeed(), 2));
        point.setAltitude(scaleOrNull(payload.getAltitude(), 2));
        point.setAccuracy(scaleOrNull(payload.getAccuracy(), 2));
        Integer direction = payload.getDirection();
        // 360 度与 0 度同向，统一为 0 便于存储与展示
        point.setDirection(direction != null && direction == 360 ? 0 : direction);
        point.setBattery(payload.getBattery());
        return point;
    }

    /** 单设备批次落库：TDengine 全量轨迹 + MySQL 快照 + Redis 最新位置/在线状态（各阶段互不阻断） */
    private void processDevice(Device device, List<DeviceLocationPoint> points, long onlineTtlSeconds) {
        points.sort((a, b) -> Long.compare(a.getTsMillis(), b.getTsMillis()));
        DeviceLocationPoint latest = points.get(points.size() - 1);
        boolean tdengineOk = false;
        boolean snapshotOk = false;
        boolean redisOk = false;
        try {
            tdengineOk = tdengineTrackService.appendPoints(device, points);
        } catch (Exception e) {
            log.error("写入 TDengine 轨迹失败 deviceNo={}, points={}: {}",
                    device.getDeviceNo(), points.size(), e.getMessage());
        }
        try {
            updateDeviceSnapshot(device, latest);
            snapshotOk = true;
        } catch (Exception e) {
            log.error("更新设备位置快照失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
        }
        try {
            updateRedis(device.getDeviceNo(), latest, onlineTtlSeconds);
            redisOk = true;
        } catch (Exception e) {
            log.error("更新 Redis 最新位置失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
        }
        // 实时推送（SSE）广播：失败不影响入库结果
        try {
            positionPushService.publish(device, latest);
        } catch (Exception e) {
            log.warn("广播设备实时位置失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
        }
        // 告警评估（超速/低电量）：命中写告警记录、恢复回填恢复时间；失败不影响落库
        try {
            alertEvaluateService.evaluate(device, latest);
        } catch (Exception e) {
            log.warn("告警评估失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
        }
        log.info("设备位置落库完成 deviceNo={}, points={}, latestTs={}, lng={}, lat={}, tdengine={}, mysqlSnapshot={}, redis={}",
                device.getDeviceNo(), points.size(), latest.getTsMillis(),
                latest.getLng().toPlainString(), latest.getLat().toPlainString(),
                tdengineOk ? "OK" : "FAIL", snapshotOk ? "OK" : "FAIL", redisOk ? "OK" : "FAIL");
    }

    /** 仅当该点不早于设备已有上报时间时覆盖经纬度/上报时间快照，并置为在线 */
    private void updateDeviceSnapshot(Device device, DeviceLocationPoint latest) {
        LocalDateTime reportTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(latest.getTsMillis()), BUSINESS_ZONE);
        int updated = deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, device.getId())
                .and(w -> w.isNull(Device::getLastReportTime)
                        .or().le(Device::getLastReportTime, reportTime))
                .set(Device::getLastLng, latest.getLng())
                .set(Device::getLastLat, latest.getLat())
                .set(Device::getLastReportTime, reportTime)
                .set(Device::getStatus, 1));
        if (updated == 0) {
            // 乱序的旧时间点不覆盖位置快照，但设备此刻确有上报，仍标记在线
            deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                    .eq(Device::getId, device.getId())
                    .set(Device::getStatus, 1));
        }
    }

    /**
     * 更新 Redis：
     * <ul>
     *   <li>{@code device:latest:{deviceNo}} Hash：lng/lat/speed/direction/altitude/accuracy/battery/ts(毫秒)，仅较新时间点覆盖</li>
     *   <li>{@code device:online:{deviceNo}} String "1"，TTL 取系统参数 {@code device.offline-timeout-seconds}（默认 300 秒）</li>
     * </ul>
     */
    private void updateRedis(String deviceNo, DeviceLocationPoint latest, long onlineTtlSeconds) {
        String latestKey = LATEST_KEY_PREFIX + deviceNo;
        HashOperations<String, String, String> hashOps = stringRedisTemplate.opsForHash();
        Object storedTs = hashOps.get(latestKey, "ts");
        long storedTsValue = parseLong(storedTs);
        if (latest.getTsMillis() >= storedTsValue) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("lng", latest.getLng().toPlainString());
            values.put("lat", latest.getLat().toPlainString());
            if (latest.getSpeed() != null) {
                values.put("speed", latest.getSpeed().toPlainString());
            }
            if (latest.getDirection() != null) {
                values.put("direction", String.valueOf(latest.getDirection()));
            }
            if (latest.getAltitude() != null) {
                values.put("altitude", latest.getAltitude().toPlainString());
            }
            if (latest.getAccuracy() != null) {
                values.put("accuracy", latest.getAccuracy().toPlainString());
            }
            if (latest.getBattery() != null) {
                values.put("battery", String.valueOf(latest.getBattery()));
            }
            values.put("ts", String.valueOf(latest.getTsMillis()));
            hashOps.putAll(latestKey, values);
        }
        stringRedisTemplate.opsForValue().set(
                ONLINE_KEY_PREFIX + deviceNo, "1", Duration.ofSeconds(onlineTtlSeconds));
    }

    private void reject(ConsumerRecord<String, String> record, String reason) {
        totalRejected.incrementAndGet();
        log.warn("丢弃设备位置报文 deviceNo={}, partition={}, offset={}, reason={}",
                record.key(), record.partition(), record.offset(), reason);
    }

    private void maybeLogStats() {
        long now = System.currentTimeMillis();
        long previous = lastStatsLogAt.get();
        if (now - previous < 5000) {
            return;
        }
        if (lastStatsLogAt.compareAndSet(previous, now)) {
            log.info("位置消息消费累计：接收 {} 条，接受 {} 条，丢弃 {} 条",
                    totalReceived.get(), totalAccepted.get(), totalRejected.get());
        }
    }

    private long parseLong(Object value) {
        if (value == null) {
            return Long.MIN_VALUE;
        }
        try {
            return Long.parseLong(value.toString().trim());
        } catch (NumberFormatException e) {
            return Long.MIN_VALUE;
        }
    }

    private BigDecimal scaleOrNull(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }

    private static final class Candidate {
        private final ConsumerRecord<String, String> record;
        private final MqttLocationPayload payload;

        private Candidate(ConsumerRecord<String, String> record, MqttLocationPayload payload) {
            this.record = record;
            this.payload = payload;
        }
    }

    private static final class DeviceBucket {
        private final Device device;
        private final List<DeviceLocationPoint> points = new ArrayList<>();

        private DeviceBucket(Device device) {
            this.device = device;
        }
    }
}
