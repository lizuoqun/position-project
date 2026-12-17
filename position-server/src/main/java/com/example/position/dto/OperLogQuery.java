package com.example.position.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 操作日志查询参数
 */
@Data
public class OperLogQuery {

    /** 操作人账号（模糊查询） */
    private String username;

    /** 操作模块（模糊查询） */
    private String module;

    /** 操作类型 */
    private String type;

    /** 结果: 1成功 0失败 */
    private Integer status;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    private long pageNum = 1;

    private long pageSize = 10;
}
