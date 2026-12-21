package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 设备位置上报表展示对象
 */
@Data
public class DeviceReportVO {

    private Long id;
    private Long deviceId;
    private String deviceNo;
    private String deviceName;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal altitude;
    private BigDecimal speed;
    private Integer direction;
    private BigDecimal accuracy;
    private Integer battery;
    private LocalDateTime reportTime;
    private LocalDateTime createdAt;
}
