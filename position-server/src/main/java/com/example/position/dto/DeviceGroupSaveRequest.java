package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 设备分组新增/修改请求
 */
@Data
public class DeviceGroupSaveRequest {

    /** 修改时传入的分组 ID */
    private Long id;

    @NotBlank(message = "分组名称不能为空")
    @Size(max = 128, message = "分组名称最多128字符")
    private String groupName;

    /** 所属用户ID（选填） */
    private Long ownerId;

    /** 上级分组ID, 0 为顶级 */
    private Long parentId = 0L;

    private Integer sort = 0;
}
