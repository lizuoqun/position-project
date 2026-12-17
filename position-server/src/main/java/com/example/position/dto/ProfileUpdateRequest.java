package com.example.position.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 个人信息修改请求（仅允许修改个人资料，不含账号、状态、密码等字段）
 */
@Data
public class ProfileUpdateRequest {

    @Size(max = 64, message = "昵称最多64字符")
    private String nickname;

    @Size(max = 20, message = "手机号最多20字符")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱最多128字符")
    private String email;

    @Size(max = 255, message = "头像URL最多255字符")
    private String avatar;
}
