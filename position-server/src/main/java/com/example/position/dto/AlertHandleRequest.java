package com.example.position.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 告警处理请求
 */
@Data
public class AlertHandleRequest {

    /** 处理状态：1已处理 2已忽略 */
    @NotNull(message = "处理状态不能为空")
    private Integer handleStatus;

    /** 告警记录ID列表 */
    @NotNull(message = "告警记录不能为空")
    private List<Long> ids;

    /** 处理信息（处理说明，可空） */
    @Size(max = 200, message = "处理信息不能超过 200 个字符")
    private String handleRemark;
}
