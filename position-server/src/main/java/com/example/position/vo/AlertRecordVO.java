package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警记录对外展示对象（带设备名称、处理人名称）
 */
@Data
public class AlertRecordVO {

    private Long id;
    private Long ruleId;
    private String ruleName;
    private Long userId;
    private String userName;
    private Long deviceId;
    private String deviceNo;
    private String deviceName;
    /** 告警类型：1离线 2超速 3越界 4静止超时 5低电量 */
    private Integer alertType;
    private String alertContent;
    private BigDecimal lng;
    private BigDecimal lat;
    /** 处理状态：0未处理 1已处理 2已忽略 */
    private Integer handleStatus;
    private Long handleUser;
    private String handleUserName;
    private LocalDateTime handleTime;
    private LocalDateTime alertTime;
}
