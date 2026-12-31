package com.example.position.vo;

import lombok.Data;

import java.util.List;

/**
 * SSE 推送票据：EventSource 无法携带 Authorization 头，改用一次性票据鉴权
 */
@Data
public class PushTicketVO {

    /** 一次性票据（60 秒内有效，仅可使用一次） */
    private String ticket;

    /** 票据有效期（秒） */
    private long expiresIn;

    /** 本次订阅的设备ID */
    private List<Long> deviceIds;
}
