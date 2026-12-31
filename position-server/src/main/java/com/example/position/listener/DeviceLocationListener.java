package com.example.position.listener;

import com.example.position.service.DeviceLocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 设备位置 Kafka 批量消费监听器。
 * <p>消费 MQTT 桥接写入的 {@code device-location} 主题（消息 Key 为 deviceNo），
 * 交给 {@link DeviceLocationService} 做鉴权、校验并写入 TDengine / Redis / MySQL 快照。
 * 采用批量监听 + 手动立即提交：单条坏消息在服务内消化（记录日志后丢弃），不会阻塞分区；
 * 处理结束后无论成功与否都提交位点，避免毒消息无限重试。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceLocationListener {

    private final DeviceLocationService deviceLocationService;

    @KafkaListener(
            id = "device-location-consumer",
            topics = "${ingest.kafka-topic:device-location}",
            groupId = "${spring.kafka.consumer.group-id:position-consumer-group}",
            autoStartup = "${ingest.consumer-enabled:true}"
    )
    public void onBatch(List<ConsumerRecord<String, String>> records, Acknowledgment acknowledgment) {
        try {
            deviceLocationService.ingestBatch(records);
        } catch (Exception e) {
            log.error("处理设备位置 Kafka 批次异常，本批 {} 条已跳过: {}",
                    records == null ? 0 : records.size(), e.getMessage(), e);
        } finally {
            if (acknowledgment != null) {
                acknowledgment.acknowledge();
            }
        }
    }
}
