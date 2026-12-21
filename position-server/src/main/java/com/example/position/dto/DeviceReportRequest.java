package com.example.position.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 模拟设备位置上报请求
 */
@Data
public class DeviceReportRequest {

    @NotNull(message = "请选择上报设备")
    private Long deviceId;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180", message = "经度范围应为 -180 ~ 180")
    @DecimalMax(value = "180", message = "经度范围应为 -180 ~ 180")
    private BigDecimal lng;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90", message = "纬度范围应为 -90 ~ 90")
    @DecimalMax(value = "90", message = "纬度范围应为 -90 ~ 90")
    private BigDecimal lat;

    /** 海拔（米） */
    @DecimalMin(value = "-500", message = "海拔范围应为 -500 ~ 10000 米")
    @DecimalMax(value = "10000", message = "海拔范围应为 -500 ~ 10000 米")
    private BigDecimal altitude;

    /** 速度（km/h） */
    @DecimalMin(value = "0", message = "速度范围应为 0 ~ 500 km/h")
    @DecimalMax(value = "500", message = "速度范围应为 0 ~ 500 km/h")
    private BigDecimal speed;

    /** 方向角（0-359 度） */
    @Min(value = 0, message = "方向角范围应为 0 ~ 359 度")
    @Max(value = 359, message = "方向角范围应为 0 ~ 359 度")
    private Integer direction;

    /** 定位精度（米） */
    @DecimalMin(value = "0", message = "定位精度范围应为 0 ~ 10000 米")
    @DecimalMax(value = "10000", message = "定位精度范围应为 0 ~ 10000 米")
    private BigDecimal accuracy;

    /** 电量（0-100） */
    @Min(value = 0, message = "电量范围应为 0 ~ 100")
    @Max(value = 100, message = "电量范围应为 0 ~ 100")
    private Integer battery;

    /** 上报时间，留空取当前时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime reportTime;
}
