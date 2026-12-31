package com.example.position.dto;

import lombok.Data;

import java.util.List;

/**
 * 申请 SSE 推送票据请求
 */
@Data
public class PushTicketRequest {

    /** 需要实时监控的设备ID（去重后最多 10 台） */
    private List<Long> deviceIds;
}
