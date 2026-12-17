package com.example.position.dto;

import lombok.Data;

/**
 * 角色管理查询参数
 */
@Data
public class RoleQuery {

    /** 角色名称（模糊查询） */
    private String roleName;

    /** 角色标识（模糊查询） */
    private String roleCode;

    /** 状态: 1正常 0停用 */
    private Integer status;

    private long pageNum = 1;

    private long pageSize = 10;
}
