package com.example.position.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 告警规则新增/修改请求
 */
@Data
public class AlertRuleSaveRequest {

    /** 修改时传入的规则 ID */
    private Long id;

    @NotNull(message = "所属用户不能为空")
    private Long userId;

    @NotBlank(message = "规则名称不能为空")
    @Size(max = 128, message = "规则名称最多128字符")
    private String ruleName;

    /** 类型：1离线 2超速 3越界 4静止超时 5低电量 */
    @NotNull(message = "告警类型不能为空")
    @Min(value = 1, message = "告警类型只能为 1~5")
    @Max(value = 5, message = "告警类型只能为 1~5")
    private Integer alertType;

    /** 阈值（速度 km/h 或电量 %） */
    private BigDecimal threshold;

    /** 范围：1全部设备 2指定设备 */
    @NotNull(message = "设备范围不能为空")
    @Min(value = 1, message = "设备范围只能为 1(全部设备) 或 2(指定设备)")
    @Max(value = 2, message = "设备范围只能为 1(全部设备) 或 2(指定设备)")
    private Integer deviceScope;

    /** 指定设备 ID 列表 JSON（deviceScope=2 时必填） */
    @Size(max = 4000, message = "指定设备列表过长")
    private String deviceIds;

    /** 通知方式：station,sms,email */
    @Size(max = 64, message = "通知方式最多64字符")
    private String noticeWay;

    /** 状态：1启用 0停用 */
    private Integer status;
}
