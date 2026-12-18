package com.example.position.dto;

import lombok.Data;

/**
 * 告警记录查询参数
 */
@Data
public class AlertRecordQuery {

    /** 关键字（设备编号 / 告警内容模糊匹配） */
    private String keyword;

    /** 告警类型：1离线 2超速 3越界 4静止超时 5低电量 */
    private Integer alertType;

    /** 处理状态：0未处理 1已处理 2已忽略 */
    private Integer handleStatus;

    /** 设备ID */
    private Long deviceId;

    /** 所属用户ID */
    private Long userId;

    /** 起始时间 */
    private String startTime;

    /** 结束时间 */
    private String endTime;

    private long pageNum = 1;

    private long pageSize = 10;
}
