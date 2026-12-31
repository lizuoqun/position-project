package com.example.position.service;

import com.example.position.config.IngestProperties;
import com.example.position.config.MqttProperties;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MQTT→Kafka 位置接入桥接器。
 * <p>
 * 当前部署的 EMQX 5.5 开源版不包含 Kafka 数据集成（属企业版能力），因此由后端内嵌的 Paho 客户端
 * 订阅 EMQX 上报主题 {@code device/{deviceNo}/location}，解析出设备编号作为消息 Key，原样转发到
 * Kafka 主题（默认 {@code device-location}），由 {@code DeviceLocationListener} 批量消费、鉴权并入库。
 * 这样既保留了 Kafka 的削峰缓冲作用，也不依赖企业版桥接。</p>
 *
 * <p>连接异常（EMQX 未启动/重启）时每 5 秒自动重试，不阻塞应用启动；收到 SIGTERM/应用关闭时优雅断开。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MqttIngestBridge {

    /** 上报主题匹配：提取 deviceNo */
    private static final Pattern REPORT_TOPIC_PATTERN = Pattern.compile("^device/([^/]+)/location$");
    private static final long RECONNECT_INTERVAL_SECONDS = 5;

    private final MqttProperties mqttProperties;
    private final IngestProperties ingestProperties;
    private final KafkaTemplate<String, String> kafkaTemplate;

    private final AtomicLong received = new AtomicLong();
    private final AtomicLong forwarded = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();

    private final Object lifecycleLock = new Object();
    private ScheduledExecutorService executor;
    private volatile MqttClient client;

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!ingestProperties.isBridgeEnabled()) {
            log.info("MQTT→Kafka 桥接已禁用（ingest.bridge-enabled=false）");
            return;
        }
        executor = Executors.newScheduledThreadPool(1, r -> {
            Thread t = new Thread(r, "mqtt-ingest-bridge");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleWithFixedDelay(this::ensureConnected, 0, RECONNECT_INTERVAL_SECONDS, TimeUnit.SECONDS);
        executor.scheduleWithFixedDelay(this::logStats, 60, 60, TimeUnit.SECONDS);
        log.info("MQTT→Kafka 桥接已启动 broker={}, clientId={}, topic={}, kafkaTopic={}",
                mqttProperties.getBrokerUrl(), mqttProperties.getClientId(),
                mqttProperties.getTopic().getReport(), ingestProperties.getKafkaTopic());
    }

    @PreDestroy
    public void stop() {
        if (executor != null) {
            executor.shutdownNow();
        }
        synchronized (lifecycleLock) {
            closeClient();
        }
        if (received.get() > 0) {
            log.info("MQTT→Kafka 桥接已停止，累计接收 {} 条，转发成功 {} 条，失败 {} 条",
                    received.get(), forwarded.get(), failed.get());
        }
    }

    /** 未连接时创建客户端并连接，已连接时直接返回 */
    private void ensureConnected() {
        synchronized (lifecycleLock) {
            MqttClient current = client;
            if (current != null && current.isConnected()) {
                return;
            }
            if (current != null) {
                closeClient();
            }
            try {
                MqttClient newClient = new MqttClient(
                        mqttProperties.getBrokerUrl(), mqttProperties.getClientId(), new MemoryPersistence());
                newClient.setCallback(new BridgeCallback(newClient));
                MqttConnectOptions options = new MqttConnectOptions();
                options.setCleanSession(false);
                options.setAutomaticReconnect(false); // 由 ensureConnected 统一重连
                options.setKeepAliveInterval(mqttProperties.getKeepAliveSeconds());
                options.setConnectionTimeout(mqttProperties.getConnectionTimeoutSeconds());
                if (StringUtils.hasText(mqttProperties.getUsername())) {
                    options.setUserName(mqttProperties.getUsername());
                }
                if (StringUtils.hasText(mqttProperties.getPassword())) {
                    options.setPassword(mqttProperties.getPassword().toCharArray());
                }
                newClient.connect(options);
                client = newClient;
                subscribe(newClient);
            } catch (Exception e) {
                log.warn("MQTT 桥接连接 EMQX 失败（{} 秒后重试）: {}", RECONNECT_INTERVAL_SECONDS, e.getMessage());
                closeClient();
            }
        }
    }

    private void subscribe(MqttClient mqttClient) {
        try {
            mqttClient.subscribe(mqttProperties.getTopic().getReport(), mqttProperties.getQos());
        } catch (MqttException e) {
            log.error("MQTT 桥接订阅主题失败 topic={}: {}", mqttProperties.getTopic().getReport(), e.getMessage());
        }
    }

    /** 收到 MQTT 报文：按主题解析 deviceNo 并转发 Kafka（key=deviceNo，保证同设备有序） */
    private void forward(String topic, MqttMessage message) {
        received.incrementAndGet();
        Matcher matcher = REPORT_TOPIC_PATTERN.matcher(topic);
        if (!matcher.matches()) {
            failed.incrementAndGet();
            log.warn("MQTT 桥接忽略不匹配的上报主题: {}", topic);
            return;
        }
        String deviceNo = matcher.group(1);
        String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
        try {
            kafkaTemplate.send(ingestProperties.getKafkaTopic(), deviceNo, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            failed.incrementAndGet();
                            log.error("MQTT→Kafka 转发失败 deviceNo={}, topic={}: {}",
                                    deviceNo, ingestProperties.getKafkaTopic(), ex.getMessage());
                        } else {
                            forwarded.incrementAndGet();
                        }
                    });
        } catch (Exception e) {
            failed.incrementAndGet();
            log.error("MQTT→Kafka 转发异常 deviceNo={}: {}", deviceNo, e.getMessage());
        }
    }

    private void logStats() {
        if (received.get() > 0) {
            log.info("MQTT→Kafka 桥接统计：接收 {} 条，转发成功 {} 条，失败 {} 条",
                    received.get(), forwarded.get(), failed.get());
        }
    }

    private void closeClient() {
        MqttClient current = client;
        client = null;
        if (current == null) {
            return;
        }
        try {
            if (current.isConnected()) {
                current.disconnect();
            }
        } catch (Exception ignored) {
            // 忽略断开异常
        }
        try {
            current.close();
        } catch (Exception ignored) {
            // 忽略关闭异常
        }
    }

    /** MQTT 回调：连接完成后重新订阅（cleanSession=false 时也确保订阅存在） */
    private class BridgeCallback implements MqttCallbackExtended {

        private final MqttClient mqttClient;

        private BridgeCallback(MqttClient mqttClient) {
            this.mqttClient = mqttClient;
        }

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            if (reconnect) {
                log.info("MQTT 桥接已重新连接 {}", serverURI);
                subscribe(mqttClient);
            } else {
                log.info("MQTT 桥接已连接 {}", serverURI);
            }
        }

        @Override
        public void connectionLost(Throwable cause) {
            log.warn("MQTT 桥接连线断开，{} 秒后重连: {}",
                    RECONNECT_INTERVAL_SECONDS, cause == null ? "unknown" : cause.getMessage());
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            forward(topic, message);
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
            // 仅订阅侧，无发布确认
        }
    }
}
