package com.example.position.alert;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.position.entity.AlertRule;
import com.example.position.entity.Device;
import com.example.position.mapper.AlertRuleMapper;
import com.example.position.service.ConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 告警规则缓存：把启用中的规则按所属用户分组缓存在内存，避免每次位置上报都查库。
 * <p>
 * 缓存有效期取配置管理表 sys_config 的 {@code alert.rule-cache-refresh-seconds}（默认 60 秒）；
 * 规则新增/修改/删除/启停时由 AlertRuleService 主动调用 {@link #invalidate()} 立即失效。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlertRuleCache {

    private static final String REFRESH_SECONDS_CONFIG_KEY = "alert.rule-cache-refresh-seconds";
    private static final int DEFAULT_REFRESH_SECONDS = 60;
    /** 刷新间隔下限，避免配置过小导致频繁查库 */
    private static final int MIN_REFRESH_SECONDS = 10;

    private final AlertRuleMapper ruleMapper;
    private final ConfigService configService;
    private final ObjectMapper objectMapper;

    /** userId -> 该用户启用中的规则 */
    private volatile Map<Long, List<CachedRule>> rulesByUser = Map.of();

    /** 下次允许刷新缓存的时间戳，0 表示需要立即刷新 */
    private volatile long nextRefreshAt = 0L;

    /** 匹配设备命中的启用规则（规则只对规则所属用户名下的设备生效） */
    public List<AlertRule> matchRules(Device device) {
        if (device == null || device.getId() == null || device.getOwnerId() == null) {
            return List.of();
        }
        ensureLoaded();
        List<CachedRule> candidates = rulesByUser.get(device.getOwnerId());
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        List<AlertRule> matched = new ArrayList<>(candidates.size());
        for (CachedRule candidate : candidates) {
            if (candidate.scopeAll() || candidate.deviceIds().contains(device.getId())) {
                matched.add(candidate.rule());
            }
        }
        return matched;
    }

    /** 规则变更后清空有效期，下次取值时重建缓存 */
    public void invalidate() {
        nextRefreshAt = 0L;
    }

    private void ensureLoaded() {
        if (System.currentTimeMillis() < nextRefreshAt) {
            return;
        }
        synchronized (this) {
            if (System.currentTimeMillis() < nextRefreshAt) {
                return;
            }
            reload();
        }
    }

    private void reload() {
        try {
            List<AlertRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<AlertRule>()
                    .eq(AlertRule::getStatus, 1));
            Map<Long, List<CachedRule>> grouped = new HashMap<>();
            for (AlertRule rule : rules) {
                if (rule.getUserId() == null || rule.getAlertType() == null) {
                    continue;
                }
                grouped.computeIfAbsent(rule.getUserId(), k -> new ArrayList<>())
                        .add(new CachedRule(rule, parseDeviceIds(rule)));
            }
            rulesByUser = grouped;
            log.debug("告警规则缓存已刷新：启用规则 {} 条", rules.size());
        } catch (Exception e) {
            // 加载失败时沿用旧缓存，避免位置上报被拖垮
            log.warn("加载告警规则缓存失败，沿用旧缓存: {}", e.getMessage());
        } finally {
            int seconds = Math.max(configService.getInt(REFRESH_SECONDS_CONFIG_KEY, DEFAULT_REFRESH_SECONDS),
                    MIN_REFRESH_SECONDS);
            nextRefreshAt = System.currentTimeMillis() + seconds * 1000L;
        }
    }

    /** 解析规则指定的设备ID列表（device_scope 非 2 时表示全部设备，无需解析） */
    private Set<Long> parseDeviceIds(AlertRule rule) {
        if (rule.getDeviceScope() == null || rule.getDeviceScope() != 2
                || !StringUtils.hasText(rule.getDeviceIds())) {
            return Set.of();
        }
        try {
            JsonNode node = objectMapper.readTree(rule.getDeviceIds());
            if (!node.isArray()) {
                return Set.of();
            }
            Set<Long> ids = new HashSet<>();
            for (JsonNode item : node) {
                if (item.canConvertToLong()) {
                    ids.add(item.asLong());
                }
            }
            return ids;
        } catch (Exception e) {
            log.warn("告警规则指定设备列表解析失败 ruleId={}, deviceIds={}: {}",
                    rule.getId(), rule.getDeviceIds(), e.getMessage());
            return Set.of();
        }
    }

    private record CachedRule(AlertRule rule, Set<Long> deviceIds) {

        /** 规则范围为全部设备（或未配置范围） */
        boolean scopeAll() {
            return rule.getDeviceScope() == null || rule.getDeviceScope() != 2;
        }
    }
}
