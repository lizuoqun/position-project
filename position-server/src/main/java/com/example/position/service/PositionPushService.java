package com.example.position.service;

import com.example.position.config.PushProperties;
import com.example.position.dto.DeviceLocationPoint;
import com.example.position.entity.Device;
import com.example.position.mapper.DeviceMapper;
import com.example.position.vo.PushLocationVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单设备实时监控推送服务：SSE 首帧快照 + 1 秒聚合增量推送 + 断连/离线事件。
 *
 * <p>位置数据由 Kafka 单消费组落到某一台实例，为保证任意实例上的连接都能收到（多实例部署），
 * 入库成功后统一通过 Redis Pub/Sub（{@link #CHANNEL}）广播，各实例只把消息缓存到本实例确实有会话订阅的设备上，
 * 再由定时任务按 {@code push.sse.push-interval-ms} 聚合推送，避免每条上报都触发一次网络写。</p>
 *
 * <p>推送节奏与数据访问：每 1 秒遍历会话读内存缓存，只有时间戳变新才推送；离线判定基于最后上报时间，
 * 超过 {@code device.offline-timeout-seconds} 只推送一次离线事件，不在推送线程中查 Redis/MySQL。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PositionPushService implements MessageListener {

    /** 位置事件广播频道（各实例共享） */
    public static final String CHANNEL = "push:device-location";

    private static final String OFFLINE_TIMEOUT_CONFIG_KEY = "device.offline-timeout-seconds";
    private static final int DEFAULT_OFFLINE_TIMEOUT_SECONDS = 300;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final PushProperties pushProperties;
    private final PushSessionRegistry sessionRegistry;
    private final StringRedisTemplate stringRedisTemplate;
    private final DeviceMapper deviceMapper;
    private final ConfigService configService;
    private final ObjectMapper objectMapper;

    /** 本实例关注设备的最新位置（只缓存有会话订阅的设备） */
    private final Map<Long, PushLocationVO> latestCache = new ConcurrentHashMap<>();

    /** 位置入库成功后广播事件：先更新本实例缓存（减少跨实例延迟），再 PUBLISH 给其他实例 */
    public void publish(Device device, DeviceLocationPoint point) {
        PushLocationVO vo = new PushLocationVO();
        vo.setDeviceId(device.getId());
        vo.setDeviceNo(device.getDeviceNo());
        vo.setLng(point.getLng());
        vo.setLat(point.getLat());
        vo.setSpeed(point.getSpeed());
        vo.setDirection(point.getDirection());
        vo.setAltitude(point.getAltitude());
        vo.setAccuracy(point.getAccuracy());
        vo.setBattery(point.getBattery());
        vo.setTs(point.getTsMillis());
        vo.setOnline(true);
        cacheIfSubscribed(vo);
        try {
            stringRedisTemplate.convertAndSend(CHANNEL, objectMapper.writeValueAsString(vo));
        } catch (Exception e) {
            log.warn("广播设备位置事件失败 deviceNo={}: {}", device.getDeviceNo(), e.getMessage());
        }
    }

    /** 订阅其他实例广播的位置事件 */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            PushLocationVO vo = objectMapper.readValue(
                    new String(message.getBody(), StandardCharsets.UTF_8), PushLocationVO.class);
            cacheIfSubscribed(vo);
        } catch (Exception e) {
            log.warn("解析设备位置广播消息失败: {}", e.getMessage());
        }
    }

    /** 新会话首帧：返回订阅设备的最新位置（Redis 最新位置优先，缺失时回退 MySQL 快照），并初始化推送状态 */
    public void startSession(PushSession session) {
        List<PushLocationVO> snapshot = buildSnapshot(session.getDeviceIds());
        long now = System.currentTimeMillis();
        long offlineMillis = offlineTimeoutMillis();
        for (PushLocationVO vo : snapshot) {
            PushSession.DeviceState state = session.state(vo.getDeviceId());
            Long ts = vo.getTs();
            boolean online = ts != null && now - ts <= offlineMillis;
            vo.setOnline(online);
            if (ts != null) {
                state.init(ts, online);
            }
        }
        send(session, SseEmitter.event().name("snapshot").data(snapshot, MediaType.APPLICATION_JSON));
    }

    /** 1 秒聚合推送：增量位置、离线事件、心跳（同一次遍历完成，避免每连接多次扫描） */
    @Scheduled(fixedDelayString = "${push.sse.push-interval-ms:1000}")
    public void pushTick() {
        Collection<PushSession> sessions = sessionRegistry.sessions();
        if (sessions.isEmpty()) {
            latestCache.clear();
            return;
        }
        long now = System.currentTimeMillis();
        long offlineMillis = offlineTimeoutMillis();
        // 会话结束后不再缓存其设备，避免长期占用内存
        latestCache.keySet().removeIf(deviceId -> !sessionRegistry.isSubscribed(deviceId));

        for (PushSession session : sessions) {
            List<PushLocationVO> changes = new ArrayList<>();
            List<Long> offlineIds = new ArrayList<>();
            for (Long deviceId : session.getDeviceIds()) {
                PushSession.DeviceState state = session.state(deviceId);
                PushLocationVO latest = latestCache.get(deviceId);
                if (latest != null && latest.getTs() != null) {
                    Long lastTs = state.getLastTs();
                    if (lastTs == null || latest.getTs() > lastTs) {
                        state.markPushed(latest.getTs());
                        changes.add(latest);
                    }
                }
                Long currentTs = state.getLastTs();
                if (state.isOnline() && currentTs != null && now - currentTs > offlineMillis) {
                    state.markOffline();
                    offlineIds.add(deviceId);
                }
            }
            if (!changes.isEmpty()) {
                send(session, SseEmitter.event().name("location").data(changes, MediaType.APPLICATION_JSON));
            }
            if (!offlineIds.isEmpty()) {
                send(session, SseEmitter.event().name("offline")
                        .data(Map.of("deviceIds", offlineIds, "ts", now), MediaType.APPLICATION_JSON));
            }
            if (session.heartbeatDue(now, pushProperties.getHeartbeatIntervalMs())) {
                send(session, SseEmitter.event().comment("heartbeat"));
            }
        }
    }

    /** 推送失败（连接已断开）时注销会话并关闭连接 */
    private void send(PushSession session, SseEmitter.SseEventBuilder event) {
        try {
            session.getEmitter().send(event);
        } catch (Exception e) {
            log.debug("SSE 推送失败，关闭会话 sessionId={}: {}", session.getId(), e.getMessage());
            sessionRegistry.unregister(session.getId());
            try {
                session.getEmitter().complete();
            } catch (Exception ignored) {
                // 连接已关闭，忽略
            }
        }
    }

    private void cacheIfSubscribed(PushLocationVO vo) {
        Long deviceId = vo.getDeviceId();
        if (deviceId == null || vo.getTs() == null || !sessionRegistry.isSubscribed(deviceId)) {
            return;
        }
        latestCache.merge(deviceId, vo, (oldValue, newValue) ->
                oldValue.getTs() == null || newValue.getTs() >= oldValue.getTs() ? newValue : oldValue);
    }

    /** 组装首帧快照：优先取 Redis 最新位置，缺失时回退 MySQL 设备快照 */
    private List<PushLocationVO> buildSnapshot(Collection<Long> deviceIds) {
        List<Device> devices = deviceMapper.selectBatchIds(deviceIds);
        List<PushLocationVO> snapshot = new ArrayList<>(devices.size());
        for (Device device : devices) {
            PushLocationVO vo = new PushLocationVO();
            vo.setDeviceId(device.getId());
            vo.setDeviceNo(device.getDeviceNo());
            if (!fillFromRedis(device, vo)) {
                fillFromDeviceSnapshot(device, vo);
            }
            snapshot.add(vo);
        }
        return snapshot;
    }

    /** 读取 Redis 最新位置 Hash，返回是否取到有效位置 */
    private boolean fillFromRedis(Device device, PushLocationVO vo) {
        HashOperations<String, String, String> hashOps = stringRedisTemplate.opsForHash();
        Map<String, String> entries = hashOps.entries(DeviceLocationService.LATEST_KEY_PREFIX + device.getDeviceNo());
        if (entries == null || entries.isEmpty()) {
            return false;
        }
        Long ts = parseLong(entries.get("ts"));
        if (ts == null) {
            return false;
        }
        vo.setTs(ts);
        vo.setLng(parseDecimal(entries.get("lng")));
        vo.setLat(parseDecimal(entries.get("lat")));
        vo.setSpeed(parseDecimal(entries.get("speed")));
        vo.setAltitude(parseDecimal(entries.get("altitude")));
        vo.setAccuracy(parseDecimal(entries.get("accuracy")));
        vo.setDirection(parseInteger(entries.get("direction")));
        vo.setBattery(parseInteger(entries.get("battery")));
        return vo.getLng() != null && vo.getLat() != null;
    }

    /** Redis 无数据时回退 MySQL 设备快照（最后位置与最后上报时间） */
    private void fillFromDeviceSnapshot(Device device, PushLocationVO vo) {
        if (device.getLastLng() == null || device.getLastLat() == null) {
            return;
        }
        vo.setLng(device.getLastLng());
        vo.setLat(device.getLastLat());
        LocalDateTime lastReportTime = device.getLastReportTime();
        if (lastReportTime != null) {
            vo.setTs(lastReportTime.atZone(BUSINESS_ZONE).toInstant().toEpochMilli());
        }
    }

    private long offlineTimeoutMillis() {
        int seconds = configService.getInt(OFFLINE_TIMEOUT_CONFIG_KEY, DEFAULT_OFFLINE_TIMEOUT_SECONDS);
        return Math.max(seconds, 1) * 1000L;
    }

    private Long parseLong(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInteger(String value) {
        Long parsed = parseLong(value);
        return parsed == null ? null : parsed.intValue();
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
