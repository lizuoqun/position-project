package com.example.position.service;

import lombok.Getter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单设备实时监控推送会话：一条 SSE 连接对应一个会话，保存订阅设备与每台设备的最近推送状态。
 *
 * <p>推送状态用于 1 秒节流：一帧内同一设备只推送最后一次位置，且只有时间戳变新才推送；
 * 同时记录在线标记，用于在上报中断超过离线阈值时只推送一次离线事件。</p>
 */
@Getter
public class PushSession {

    /** 会话ID（随机串，仅服务端使用） */
    private final String id;
    /** 票据绑定的登录用户 */
    private final Long userId;
    private final SseEmitter emitter;
    private final Set<Long> deviceIds;
    private final Map<Long, DeviceState> states = new ConcurrentHashMap<>();
    /** 最近一次心跳时间（毫秒） */
    private volatile long lastHeartbeatAt = System.currentTimeMillis();

    public PushSession(String id, Long userId, Collection<Long> deviceIds, SseEmitter emitter) {
        this.id = id;
        this.userId = userId;
        this.emitter = emitter;
        this.deviceIds = Collections.unmodifiableSet(new LinkedHashSet<>(deviceIds));
    }

    /** 获取设备推送状态（设备集合在创建时固定，正常不会新增） */
    public DeviceState state(Long deviceId) {
        return states.computeIfAbsent(deviceId, key -> new DeviceState());
    }

    /** 是否到达心跳时间（到达则记录本次心跳时间） */
    public boolean heartbeatDue(long now, long intervalMs) {
        if (now - lastHeartbeatAt < intervalMs) {
            return false;
        }
        lastHeartbeatAt = now;
        return true;
    }

    /** 单设备最近推送状态 */
    @Getter
    public static final class DeviceState {

        /** 已推送给前端的最后上报时间（毫秒），为空表示尚未推送过 */
        private volatile Long lastTs;
        /** 前端视角是否在线：仅用于离线事件去重 */
        private volatile boolean online;

        public void markPushed(long ts) {
            this.lastTs = ts;
            this.online = true;
        }

        public void markOffline() {
            this.online = false;
        }

        /** 用快照/初始数据初始化状态，不触发事件 */
        public void init(long ts, boolean online) {
            this.lastTs = ts;
            this.online = online;
        }
    }
}
