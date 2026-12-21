package com.example.position.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求参数
 */
@Data
public class RegisterRequest {

    /** 登录账号：字母、数字、下划线、连字符，3~32 位 */
    @NotBlank(message = "账号不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_-]{3,32}$", message = "账号只能包含字母、数字、下划线和连字符，长度 3~32 位")
    private String username;

    /** 密码：6~64 位 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需为 6~64 位")
    private String password;

    /** 确认密码 */
    @NotBlank(message = "请再次输入密码")
    private String confirmPassword;

    /** 昵称 */
    @Size(max = 64, message = "昵称不能超过 64 个字符")
    private String nickname;

    /** 手机号（可选） */
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 邮箱（可选） */
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱不能超过 128 个字符")
    private String email;
}
