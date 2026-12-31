package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 上报点位记录展示对象（来自 TDengine 轨迹库）
 */
@Data
public class DeviceReportPointVO {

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
}
