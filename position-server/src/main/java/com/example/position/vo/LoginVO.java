package com.example.position.vo;

import lombok.Builder;
import lombok.Data;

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
}
