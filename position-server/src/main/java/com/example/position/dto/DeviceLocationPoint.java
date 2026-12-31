package com.example.position.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 通过校验、待写入存储的单条位置点（MQTT→Kafka 消费链路内部使用）
 */
@Data
public class DeviceLocationPoint {

    /** 上报时间（毫秒时间戳） */
    private long tsMillis;

    private BigDecimal lng;

    private BigDecimal lat;

    private BigDecimal speed;

    private Integer direction;

    private BigDecimal altitude;

    private BigDecimal accuracy;

    private Integer battery;
}
