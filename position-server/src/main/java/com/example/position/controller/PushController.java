package com.example.position.controller;

import com.example.position.annotation.RequirePerm;
import com.example.position.common.BusinessException;
import com.example.position.common.Result;
import com.example.position.config.PushProperties;
import com.example.position.dto.PushTicketRequest;
import com.example.position.service.PositionPushService;
import com.example.position.service.PushSession;
import com.example.position.service.PushSessionRegistry;
import com.example.position.service.PushTicketService;
import com.example.position.vo.PushTicketVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.UUID;

/**
 * 单设备实时监控推送接口（SSE）。
 *
 * <p>分两步：先用普通接口（携带 JWT）申请一次性票据并校验设备权限，再用票据建立 EventSource 连接。
 * 之所以不把 JWT 拼在 SSE URL 上，是因为 EventSource 无法自定义请求头，令牌进 URL 会留在访问日志和历史记录中。</p>
 */
@Slf4j
@RestController
@RequestMapping("/push")
@RequiredArgsConstructor
public class PushController {

    private final PushProperties pushProperties;
    private final PushTicketService pushTicketService;
    private final PushSessionRegistry pushSessionRegistry;
    private final PositionPushService positionPushService;

    /** 申请一次性推送票据（订阅设备 1~10 台，普通用户仅限本人可访问设备） */
    @PostMapping("/ticket")
    @RequirePerm("monitor:view")
    public Result<PushTicketVO> createTicket(@RequestBody PushTicketRequest request,
                                            HttpServletRequest httpRequest) {
        return Result.ok(pushTicketService.createTicket(request, httpRequest));
    }

    /** SSE 位置推送连接（凭票据访问，无需 JWT 请求头） */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam("ticket") String ticket) {
        PushTicketService.TicketPayload payload;
        try {
            payload = pushTicketService.consume(ticket);
        } catch (BusinessException e) {
            // 票据无效/过期：此时响应已是 200 的 SSE 流，用 close 事件让前端重新申请票据
            return rejected(e.getMessage());
        }

        SseEmitter emitter = new SseEmitter(pushProperties.getSessionTimeoutMs());
        PushSession session = new PushSession(
                UUID.randomUUID().toString().replace("-", ""), payload.userId(), payload.deviceIds(), emitter);
        // 先发首帧快照再注册会话，避免定时任务提前推送增量造成前端位置回退
        try {
            positionPushService.startSession(session);
        } catch (Exception e) {
            // 首帧失败不终止连接，后续增量仍可推送
            log.error("SSE 首帧快照发送失败 sessionId={}: {}", session.getId(), e.getMessage());
        }
        pushSessionRegistry.register(session);
        return emitter;
    }

    /** 票据无效时返回一个立即结束的 SSE 连接 */
    private SseEmitter rejected(String reason) {
        SseEmitter emitter = new SseEmitter(0L);
        try {
            emitter.send(SseEmitter.event().name("close")
                    .data(Map.of("reason", reason), MediaType.APPLICATION_JSON));
            emitter.complete();
        } catch (Exception e) {
            log.debug("SSE 拒绝连接时写回事件失败: {}", e.getMessage());
        }
        return emitter;
    }
}
