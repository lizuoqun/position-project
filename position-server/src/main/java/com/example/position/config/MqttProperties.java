package com.example.position.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MQTT 接入配置（前缀 mqtt）
 * <p>当前 EMQX 5.5 开源版不含 Kafka 数据集成，后端通过 Paho 客户端订阅 EMQX 上报主题，
 * 再原样转发至 Kafka，由 Kafka 消费者批量处理。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "mqtt")
public class MqttProperties {

    /** Broker 地址，如 tcp://localhost:1883 */
    private String brokerUrl = "tcp://localhost:1883";

    /** 客户端 ID，需在集群内唯一 */
    private String clientId = "position-server";

    private String username;

    private String password;

    /** 订阅 QoS（0/1/2） */
    private int qos = 1;

    /** 心跳间隔（秒） */
    private int keepAliveSeconds = 30;

    /** 连接超时（秒） */
    private int connectionTimeoutSeconds = 10;

    /** 上报主题配置 */
    private Topic topic = new Topic();

    @Data
    public static class Topic {
        /** 位置上报主题，支持 MQTT 通配符：device/{deviceNo}/location */
        private String report = "device/+/location";
    }
}
