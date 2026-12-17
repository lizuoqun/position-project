package com.example.position.dto;

import lombok.Data;

/**
 * 用户管理查询参数
 */
@Data
public class UserQuery {

    /** 登录账号（模糊查询） */
    private String username;

    /** 昵称（模糊查询） */
    private String nickname;

    /** 手机号（模糊查询） */
    private String phone;

    /** 状态: 1正常 0禁用 */
    private Integer status;

    private long pageNum = 1;

    private long pageSize = 10;
}
