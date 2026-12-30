package com.example.position.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 登录响应
 */
@Data
@Builder
public class LoginVO {

    /** JWT 访问令牌 */
    private String token;

    /** 令牌类型，固定 Bearer */
    private String tokenType;

    /** 过期时间（秒） */
    private Long expiresIn;

    private Long userId;

    private String username;

    private String nickname;

    private String avatar;

    /** 是否超级管理员（管理员可查看全部数据，普通用户仅看本人数据） */
    private Boolean admin;

    /** 当前用户拥有的权限标识（角色-权限实时计算；超级管理员返回全部启用权限标识，供前端按钮级控制） */
    private List<String> permCodes;
}
