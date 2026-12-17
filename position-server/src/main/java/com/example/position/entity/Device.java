package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 设备
 */
@Data
@TableName("device")
public class Device {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceNo;

    private String deviceName;

    private String imei;

    private String model;

    private String simNo;

    private String firmwareVersion;

    private String mqttToken;

    private Long ownerId;

    private Long groupId;

    /** 状态：0离线 1在线 2故障 3停用 */
    private Integer status;

    private BigDecimal lastLng;

    private BigDecimal lastLat;

    private LocalDateTime lastReportTime;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
