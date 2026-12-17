package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 权限（菜单/按钮）新增/修改请求
 */
@Data
public class PermissionSaveRequest {

    /** 修改时传入的权限 ID */
    private Long id;

    /** 上级权限 ID，0 为顶级 */
    private Long parentId = 0L;

    @NotBlank(message = "权限名称不能为空")
    @Size(max = 64, message = "权限名称最多64字符")
    private String permName;

    /** 类型: 1目录 2菜单 3按钮 */
    @NotNull(message = "权限类型不能为空")
    private Integer permType;

    /** 权限标识，如 device:add */
    @Size(max = 128, message = "权限标识最多128字符")
    private String permCode;

    /** 前端路由路径 */
    @Size(max = 255, message = "路由路径最多255字符")
    private String path;

    /** 前端组件路径 */
    @Size(max = 255, message = "组件路径最多255字符")
    private String component;

    /** 菜单图标 */
    @Size(max = 64, message = "图标最多64字符")
    private String icon;

    private Integer sort = 0;

    /** 是否显示: 1是 0否 */
    private Integer visible = 1;

    /** 状态: 1正常 0停用 */
    private Integer status = 1;
}
