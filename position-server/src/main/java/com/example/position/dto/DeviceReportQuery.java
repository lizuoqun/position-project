package com.example.position.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 设备位置上报表查询参数
 */
@Data
public class DeviceReportQuery {

    /** 关键字（设备编号模糊匹配） */
    private String keyword;

    /** 设备ID */
    private Long deviceId;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    private long pageNum = 1;

    private long pageSize = 10;
}
