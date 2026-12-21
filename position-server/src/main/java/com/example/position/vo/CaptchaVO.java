package com.example.position.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 图形验证码响应
 */
@Data
@Builder
public class CaptchaVO {

    /** 验证码标识，登录时一并提交给后端校验 */
    private String captchaId;

    /** 验证码图片（data:image/png;base64,...） */
    private String image;

    /** 有效期（秒） */
    private int expireSeconds;
}
