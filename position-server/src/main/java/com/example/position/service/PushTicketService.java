package com.example.position.service;

import com.example.position.common.BusinessException;
import com.example.position.dto.PushTicketRequest;
import com.example.position.security.DataScope;
import com.example.position.security.DataScopeHelper;
import com.example.position.vo.PushTicketVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * SSE 推送票据服务：浏览器 EventSource 无法携带 Authorization 头，也不能把 JWT 拼进 URL（会进日志/历史记录），
 * 因此先用普通接口（携带 JWT）申请一次性票据，再用票据建立 SSE 连接。
 *
 * <p>票据存 Redis（60 秒有效、仅能消费一次），并绑定用户与设备集合；创建票据时即完成设备数量与数据权限校验，
 * SSE 连接阶段只校验票据，不再查库。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushTicketService {

    /** 单次最多监控设备数：设备量越大，连接数与推送量越不可控 */
    public static final int MAX_DEVICES = 10;

    private static final String TICKET_KEY_PREFIX = "push:ticket:";
    private static final Duration TICKET_TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final DeviceService deviceService;
    private final DataScopeHelper dataScopeHelper;

    /** 申请一次性推送票据（普通用户仅可订阅本人拥有或被授权查看的设备） */
    public PushTicketVO createTicket(PushTicketRequest request, HttpServletRequest httpRequest) {
        List<Long> deviceIds = request == null || request.getDeviceIds() == null
                ? List.of()
                : request.getDeviceIds().stream().filter(Objects::nonNull).distinct().toList();
        if (deviceIds.isEmpty()) {
            throw new BusinessException("请选择需要监控的设备");
        }
        if (deviceIds.size() > MAX_DEVICES) {
            throw new BusinessException("单设备监控最多同时订阅 " + MAX_DEVICES + " 台设备");
        }
        DataScope scope = dataScopeHelper.requireScope(httpRequest);
        deviceService.mapAccessibleDevices(deviceIds, scope);
        Long userId = scope.userId();

        String ticket = UUID.randomUUID().toString().replace("-", "");
        try {
            String payload = objectMapper.writeValueAsString(new TicketPayload(userId, deviceIds));
            stringRedisTemplate.opsForValue().set(TICKET_KEY_PREFIX + ticket, payload, TICKET_TTL);
        } catch (JsonProcessingException e) {
            log.error("生成推送票据失败 userId={}: {}", userId, e.getMessage());
            throw new BusinessException("生成推送票据失败，请稍后重试");
        }

        PushTicketVO vo = new PushTicketVO();
        vo.setTicket(ticket);
        vo.setExpiresIn(TICKET_TTL.toSeconds());
        vo.setDeviceIds(deviceIds);
        return vo;
    }

    /** 消费票据（一次性），失效返回 401 由前端重新申请 */
    public TicketPayload consume(String ticket) {
        if (!StringUtils.hasText(ticket)) {
            throw new BusinessException(401, "缺少推送票据");
        }
        String value = stringRedisTemplate.opsForValue().getAndDelete(TICKET_KEY_PREFIX + ticket.trim());
        if (value == null) {
            throw new BusinessException(401, "推送票据无效或已过期");
        }
        try {
            return objectMapper.readValue(value, TicketPayload.class);
        } catch (JsonProcessingException e) {
            throw new BusinessException(401, "推送票据无效或已过期");
        }
    }

    /** 票据内容：用户ID + 设备ID集合 */
    public record TicketPayload(Long userId, List<Long> deviceIds) {
    }
}
