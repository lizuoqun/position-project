package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String passwordHash;

    private String nickname;

    private String phone;

    private String email;

    private String avatar;

    private Integer status;

    /** 会话版本号：登录时 +1，用于单点登录踢下线 */
    private Integer sessionVersion;

    private String lastLoginIp;

    private LocalDateTime lastLoginTime;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
