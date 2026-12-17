package com.example.position.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户新增/修改请求
 * <p>密码单独通过密码字段处理：新增必填、修改时留空表示不修改密码。</p>
 */
@Data
public class UserSaveRequest {

    /** 修改时传入的用户 ID */
    private Long id;

    @NotBlank(message = "登录账号不能为空")
    @Size(max = 64, message = "登录账号最多64字符")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "登录账号只能包含字母、数字、下划线、连字符")
    private String username;

    @Size(max = 64, message = "昵称最多64字符")
    private String nickname;

    @Size(max = 20, message = "手机号最多20字符")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱最多128字符")
    private String email;

    @Size(max = 255, message = "头像URL最多255字符")
    private String avatar;

    /** 状态: 1正常 0禁用，默认 1 */
    private Integer status = 1;

    /** 密码：新增时必填，修改时留空则不改动 */
    @Size(max = 64, message = "密码最多64字符")
    private String password;
}
