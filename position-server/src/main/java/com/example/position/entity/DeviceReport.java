package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 设备位置上报表
 */
@Data
@TableName("device_report")
public class DeviceReport {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long deviceId;

    /** 设备编号（冗余，便于历史记录展示） */
    private String deviceNo;

    private BigDecimal lng;

    private BigDecimal lat;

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

    private LocalDateTime reportTime;

    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
