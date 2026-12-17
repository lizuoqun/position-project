package com.example.position.dto;

import lombok.Data;

import java.util.List;

/**
 * 设备授权用户请求（全量覆盖“被授权查看”的用户）
 */
@Data
public class DeviceUserAssignRequest {

    /** 被授权查看的用户ID列表 */
    private List<Long> userIds;
}
