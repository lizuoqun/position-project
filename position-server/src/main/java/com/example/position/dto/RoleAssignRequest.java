package com.example.position.dto;

import lombok.Data;

import java.util.List;

/**
 * 角色分配请求（分配权限 / 分配用户共用）
 */
@Data
public class RoleAssignRequest {

    /** 权限ID列表 或 用户ID列表（全量覆盖） */
    private List<Long> ids;
}
