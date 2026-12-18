package com.example.position.dto;

import lombok.Data;

/**
 * 围栏查询参数
 */
@Data
public class GeofenceQuery {

    /** 关键字（围栏名称模糊匹配） */
    private String keyword;

    /** 类型：1圆形 2多边形 */
    private Integer fenceType;

    /** 状态：1启用 0停用 */
    private Integer status;

    /** 所属用户ID */
    private Long userId;

    private long pageNum = 1;

    private long pageSize = 10;
}
