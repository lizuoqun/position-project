package com.example.position.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE 推送会话注册表：维护本实例的全部连接，并统计各设备被订阅的会话数。
 *
 * <p>设备订阅计数用于判断是否需要缓存该设备的位置：只有本实例确实有会话关注时才保留，
 * 避免长期缓存大量无关设备的最新位置。</p>
 */
@Slf4j
@Component
public class PushSessionRegistry {

    private final Map<String, PushSession> sessions = new ConcurrentHashMap<>();
    private final Map<Long, Integer> deviceRefCounts = new ConcurrentHashMap<>();

    /** 注册会话，并挂载连接结束回调（正常完成、超时、异常均会注销） */
    public void register(PushSession session) {
        sessions.put(session.getId(), session);
        for (Long deviceId : session.getDeviceIds()) {
            deviceRefCounts.merge(deviceId, 1, Integer::sum);
        }
        SseEmitter emitter = session.getEmitter();
        emitter.onCompletion(() -> unregister(session.getId()));
        emitter.onTimeout(() -> unregister(session.getId()));
        emitter.onError(error -> unregister(session.getId()));
        log.info("SSE 会话建立 sessionId={}, userId={}, devices={}", session.getId(), session.getUserId(),
                session.getDeviceIds());
    }

    /** 注销会话（幂等） */
    public void unregister(String sessionId) {
        PushSession removed = sessions.remove(sessionId);
        if (removed == null) {
            return;
        }
        for (Long deviceId : removed.getDeviceIds()) {
            deviceRefCounts.computeIfPresent(deviceId, (key, count) -> count <= 1 ? null : count - 1);
        }
        log.info("SSE 会话结束 sessionId={}, userId={}", removed.getId(), removed.getUserId());
    }

    /** 本实例是否有会话订阅该设备 */
    public boolean isSubscribed(Long deviceId) {
        return deviceId != null && deviceRefCounts.containsKey(deviceId);
    }

    /** 本实例全部会话（遍历期间允许并发增删） */
    public Collection<PushSession> sessions() {
        return sessions.values();
    }
}
