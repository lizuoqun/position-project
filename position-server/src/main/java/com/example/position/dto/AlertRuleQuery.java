package com.example.position.dto;

import lombok.Data;

/**
 * 告警规则查询参数
 */
@Data
public class AlertRuleQuery {

    /** 关键字（规则名称模糊匹配） */
    private String keyword;

    /** 告警类型：1离线 2超速 3越界 4静止超时 5低电量 */
    private Integer alertType;

    /** 状态：1启用 0停用 */
    private Integer status;

    /** 所属用户ID */
    private Long userId;

    private long pageNum = 1;

    private long pageSize = 10;
}
