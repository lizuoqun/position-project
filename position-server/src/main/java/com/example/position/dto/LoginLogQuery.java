package com.example.position.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 登录日志查询参数
 */
@Data
public class LoginLogQuery {

    /** 登录账号（模糊查询） */
    private String username;

    /** IP 地址（模糊查询） */
    private String ip;

    /** 事件类型: 1登录 2登出 3被顶下线 */
    private Integer eventType;

    /** 结果: 1成功 0失败 */
    private Integer status;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    private long pageNum = 1;

    private long pageSize = 10;
}
