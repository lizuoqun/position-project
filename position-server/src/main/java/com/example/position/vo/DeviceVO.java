package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 设备管理对外展示对象（不暴露 MQTT 令牌明文）
 */
@Data
public class DeviceVO {

    private Long id;
    private String deviceNo;
    private String deviceName;
    private String imei;
    private String model;
    private String simNo;
    private String firmwareVersion;
    private Long ownerId;
    private String ownerName;
    private Long groupId;
    private String groupName;
    /** 状态: 0离线 1在线 2故障 3停用 */
    private Integer status;
    private BigDecimal lastLng;
    private BigDecimal lastLat;
    private LocalDateTime lastReportTime;
    /** 是否已配置 MQTT 上报令牌 */
    private Boolean tokenConfigured;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
