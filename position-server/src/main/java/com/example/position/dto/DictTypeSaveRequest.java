package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 字典类型新增/修改请求
 */
@Data
public class DictTypeSaveRequest {

    /** 修改时传入的字典类型 ID */
    private Long id;

    @NotBlank(message = "字典名称不能为空")
    @Size(max = 128, message = "字典名称最多128字符")
    private String dictName;

    @NotBlank(message = "字典类型标识不能为空")
    @Size(max = 128, message = "字典类型标识最多128字符")
    private String dictType;

    /** 状态: 1正常 0停用，默认 1 */
    private Integer status = 1;

    @Size(max = 255, message = "备注最多255字符")
    private String remark;
}
