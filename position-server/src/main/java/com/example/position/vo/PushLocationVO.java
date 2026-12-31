package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 单设备实时位置推送对象：既作为快照/增量事件的数据，也作为 Redis Pub/Sub 广播的消息体
 */
@Data
public class PushLocationVO {

    private Long deviceId;
    private String deviceNo;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal speed;
    private Integer direction;
    private BigDecimal altitude;
    private BigDecimal accuracy;
    private Integer battery;
    /** 上报时间（毫秒时间戳） */
    private Long ts;
    /** 是否在线：离线事件与快照使用，增量位置事件恒为 true */
    private Boolean online;
}
