package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 系统参数配置新增/修改请求
 */
@Data
public class ConfigSaveRequest {

    /** 修改时传入的配置 ID */
    private Long id;

    @NotBlank(message = "配置键不能为空")
    @Size(max = 128, message = "配置键最多128字符")
    private String configKey;

    @NotBlank(message = "配置名称不能为空")
    @Size(max = 128, message = "配置名称最多128字符")
    private String configName;

    @NotBlank(message = "配置值不能为空")
    @Size(max = 512, message = "配置值最多512字符")
    private String configValue;

    /** 值类型: STRING / NUMBER / BOOLEAN / JSON，默认 STRING */
    private String valueType = "STRING";

    /** 配置分组，空则归入「系统」 */
    @Size(max = 64, message = "配置分组最多64字符")
    private String configGroup;

    /** 状态: 1启用 0停用，默认 1 */
    private Integer status = 1;

    @Size(max = 255, message = "备注最多255字符")
    private String remark;
}
