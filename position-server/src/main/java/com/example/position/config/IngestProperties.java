package com.example.position.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 位置数据接入配置（前缀 ingest）：MQTT→Kafka 桥接与 Kafka 消费入库
 */
@Data
@Component
@ConfigurationProperties(prefix = "ingest")
public class IngestProperties {

    /** Kafka 位置报文主题（EMQX 上报经桥接后写入该主题，消费端再批量入库） */
    private String kafkaTopic = "device-location";

    /** 是否启用 MQTT→Kafka 桥接（关闭后仅保留 Kafka 消费端，便于独立部署/调试） */
    private boolean bridgeEnabled = true;

    /** 是否启动 Kafka 位置消费监听（关闭后不消费消息） */
    private boolean consumerEnabled = true;

    /** 允许的上报时间最大超前分钟数（避免设备时钟错误或伪造未来时间） */
    private int maxFutureMinutes = 5;

    /** 允许的上报时间最大滞后小时数（过旧数据直接丢弃，避免历史脏数据回灌） */
    private int maxPastHours = 24;
}
