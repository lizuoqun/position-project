package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 设备轨迹点（来自 TDengine）
 */
@Data
public class DeviceTrackPointVO {

    /** 上报时间 */
    private LocalDateTime ts;

    private BigDecimal lng;

    private BigDecimal lat;

    /** 速度（km/h） */
    private BigDecimal speed;

    /** 方向角（0-359 度） */
    private Integer direction;

    /** 海拔（米） */
    private BigDecimal altitude;

    /** 定位精度（米） */
    private BigDecimal accuracy;

    /** 电量（0-100） */
    private Integer battery;
}
