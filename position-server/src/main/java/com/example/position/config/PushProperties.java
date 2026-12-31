package com.example.position.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * SSE 实时推送配置（前缀 push.sse）
 */
@Data
@Component
@ConfigurationProperties(prefix = "push.sse")
public class PushProperties {

    /** 心跳间隔（毫秒）：定期发送注释帧，防止代理/网关因空闲断开连接 */
    private long heartbeatIntervalMs = 15000;

    /** 位置推送节流间隔（毫秒）：高频上报在此间隔内聚合，只推送设备最后一次位置 */
    private long pushIntervalMs = 1000;

    /** 单条 SSE 连接的服务端超时（毫秒），到期后由前端重新申请票据并重连 */
    private long sessionTimeoutMs = 1800000;
}
