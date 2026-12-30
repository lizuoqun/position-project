package com.example.position.vo;

import lombok.Data;

/**
 * 首页统计概览
 */
@Data
public class HomeStatsVO {

    /** 设备总数（未删除设备） */
    private long deviceTotal;

    /** 在线设备数（状态为 1 在线） */
    private long onlineDevices;

    /** 今日上报次数（按上报时间统计当日 00:00:00 起） */
    private long todayReports;

    /** 待处理告警数（处理状态为 0 未处理） */
    private long pendingAlerts;
}
