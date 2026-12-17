package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 字典数据新增/修改请求
 */
@Data
public class DictDataSaveRequest {

    /** 修改时传入的字典数据 ID */
    private Long id;

    @NotBlank(message = "字典类型不能为空")
    @Size(max = 128, message = "字典类型标识最多128字符")
    private String dictType;

    @NotBlank(message = "字典值不能为空")
    @Size(max = 64, message = "字典值最多64字符")
    private String dictValue;

    @NotBlank(message = "显示文本不能为空")
    @Size(max = 128, message = "显示文本最多128字符")
    private String dictLabel;

    /** 显示排序 */
    private Integer dictSort = 0;

    /** 样式类: success/danger/warning/info */
    @Size(max = 64, message = "样式类最多64字符")
    private String cssClass;

    /** 是否默认: 1是 0否 */
    private Integer isDefault = 0;

    /** 状态: 1正常 0停用，默认 1 */
    private Integer status = 1;

    @Size(max = 255, message = "备注最多255字符")
    private String remark;
}
