package com.example.position.dto;

import jakarta.validation.constraints.NotNull;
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
}
