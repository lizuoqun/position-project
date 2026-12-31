package com.example.position.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.math.BigDecimal;

/**
 * MQTT 位置上报报文（主题 device/{deviceNo}/location 的 JSON Payload）
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MqttLocationPayload {

    /** 设备编号 */
    private String deviceNo;

    /** 设备 MQTT 上报鉴权 Token，需与 device.mqtt_token 一致 */
    private String token;

    /** 经度 WGS84 */
    private BigDecimal lng;

    /** 纬度 WGS84 */
    private BigDecimal lat;

    /** 坐标系，当前仅支持 WGS84 */
    private String coordType;

    /** 海拔（米） */
    private BigDecimal altitude;

    /** 速度（km/h） */
    private BigDecimal speed;

    /** 方向角（0-359 度） */
    private Integer direction;

    /** 定位精度（米） */
    private BigDecimal accuracy;

    /** 电量（0-100） */
    private Integer battery;

    /** 上报时间（毫秒时间戳） */
    private Long timestamp;
}
