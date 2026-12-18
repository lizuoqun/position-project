package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 实时监控地图点位对象：全量返回设备展示所需的轻量字段，不暴露令牌等敏感信息
 */
@Data
public class DeviceMapPointVO {

    private Long id;
    private String deviceNo;
    private String deviceName;
    /** 状态: 0离线 1在线 2故障 3停用 */
    private Integer status;
    private BigDecimal lastLng;
    private BigDecimal lastLat;
    private LocalDateTime lastReportTime;
    private Long groupId;
    private String groupName;
    private Long ownerId;
    private String ownerName;
    /** 是否具备有效经纬度，前端据此决定是否绘制点位 */
    private Boolean hasLocation;
}
