package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警规则对外展示对象（带所属用户名）
 */
@Data
public class AlertRuleVO {

    private Long id;
    private Long userId;
    private String userName;
    private String ruleName;
    /** 类型：1离线 2超速 3越界 4静止超时 5低电量 */
    private Integer alertType;
    private BigDecimal threshold;
    /** 范围：1全部设备 2指定设备 */
    private Integer deviceScope;
    private String deviceIds;
    private String noticeWay;
    /** 状态：1启用 0停用 */
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
