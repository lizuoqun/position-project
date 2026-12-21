package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求参数
 */
@Data
public class LoginRequest {

    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 图形验证码标识（由 GET /auth/captcha 返回）
     * <p>非空校验放在 CaptchaService 中，便于通过 captcha.enabled 开关整体关闭校验</p>
     */
    private String captchaId;

    /** 图形验证码内容（4 位字母数字，忽略大小写） */
    private String captchaCode;
}
