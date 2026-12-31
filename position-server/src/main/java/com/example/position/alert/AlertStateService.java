package com.example.position.alert;

import com.example.position.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 告警状态机：用 Redis 记录「某规则在某个设备上正在告警」的状态，做到同一异常只写一条记录，
 * 异常解除时清状态并进入冷却期，避免阈值抖动反复刷屏。
 * <p>
 * 键约定：
 * <ul>
 *   <li>{@code alert:active:{ruleId}:{deviceId}} -> 告警记录ID，存在表示该规则在该设备上告警未恢复</li>
 *   <li>{@code alert:cooldown:{ruleId}:{deviceId}} -> 1，告警恢复后的冷却标记，TTL 取配置 {@code alert.cooldown-seconds}</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertStateService {

    private static final String ACTIVE_KEY_PREFIX = "alert:active:";
    private static final String COOLDOWN_KEY_PREFIX = "alert:cooldown:";
    private static final String STILL_SINCE_KEY_PREFIX = "alert:still-since:";
    /** 进行中状态最长保留时长，防止设备长期不再上报导致键永久残留 */
    private static final Duration ACTIVE_TTL = Duration.ofHours(24);
    /** 静止起始时间的保留时长，仅用于计算连续静止时长 */
    private static final Duration STILL_TTL = Duration.ofHours(24);
    private static final String COOLDOWN_SECONDS_CONFIG_KEY = "alert.cooldown-seconds";
    private static final int DEFAULT_COOLDOWN_SECONDS = 300;

    private final StringRedisTemplate stringRedisTemplate;
    private final ConfigService configService;

    /** 当前正在告警的告警记录ID，null 表示未告警或已恢复 */
    public String activeRecordId(Long ruleId, Long deviceId) {
        return stringRedisTemplate.opsForValue().get(activeKey(ruleId, deviceId));
    }

    /** 是否处于告警恢复后的冷却期 */
    public boolean inCooldown(Long ruleId, Long deviceId) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(cooldownKey(ruleId, deviceId)));
    }

    /** 标记开始告警，并绑定本次告警记录ID */
    public void markActive(Long ruleId, Long deviceId, Long recordId) {
        stringRedisTemplate.opsForValue().set(activeKey(ruleId, deviceId), String.valueOf(recordId), ACTIVE_TTL);
    }

    /** 标记告警恢复：清除进行中状态，并按配置进入冷却期 */
    public void markRecovered(Long ruleId, Long deviceId) {
        stringRedisTemplate.delete(activeKey(ruleId, deviceId));
        int cooldownSeconds = configService.getInt(COOLDOWN_SECONDS_CONFIG_KEY, DEFAULT_COOLDOWN_SECONDS);
        if (cooldownSeconds > 0) {
            stringRedisTemplate.opsForValue().set(cooldownKey(ruleId, deviceId), "1",
                    Duration.ofSeconds(cooldownSeconds));
        }
    }

    private String activeKey(Long ruleId, Long deviceId) {
        return ACTIVE_KEY_PREFIX + ruleId + ":" + deviceId;
    }

    /**
     * 记录设备开始静止的时间点（已有则沿用），返回静止起始毫秒时间戳。
     * <p>静止状态属于设备自身，与具体规则无关，因此按设备维度存储。</p>
     */
    public long markStill(Long deviceId, long tsMillis) {
        String key = STILL_SINCE_KEY_PREFIX + deviceId;
        Long existing = parseLong(stringRedisTemplate.opsForValue().get(key));
        if (existing != null) {
            return existing;
        }
        stringRedisTemplate.opsForValue().set(key, String.valueOf(tsMillis), STILL_TTL);
        return tsMillis;
    }

    /** 设备恢复移动，清除静止起始时间 */
    public void clearStill(Long deviceId) {
        stringRedisTemplate.delete(STILL_SINCE_KEY_PREFIX + deviceId);
    }

    private Long parseLong(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String cooldownKey(Long ruleId, Long deviceId) {
        return COOLDOWN_KEY_PREFIX + ruleId + ":" + deviceId;
    }
}
