package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 角色新增/修改请求
 */
@Data
public class RoleSaveRequest {

    /** 修改时传入的角色 ID */
    private Long id;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称最多64字符")
    private String roleName;

    @NotBlank(message = "角色标识不能为空")
    @Size(max = 64, message = "角色标识最多64字符")
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "角色标识只能包含字母、数字、下划线")
    private String roleCode;

    private Integer sort = 0;

    /** 状态: 1正常 0停用，默认 1 */
    private Integer status = 1;

    @Size(max = 255, message = "备注最多255字符")
    private String remark;
}
