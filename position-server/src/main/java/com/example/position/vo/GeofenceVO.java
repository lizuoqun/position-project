package com.example.position.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 围栏对外展示对象（带所属用户名）
 */
@Data
public class GeofenceVO {

    private Long id;
    private String fenceName;
    private Long userId;
    private String userName;
    /** 类型：1圆形 2多边形 */
    private Integer fenceType;
    private BigDecimal centerLng;
    private BigDecimal centerLat;
    private Integer radius;
    private String points;
    /** 告警：1进入 2离开 3进出都告警 */
    private Integer alertType;
    /** 状态：1启用 0停用 */
    private Integer status;
    /** 围栏颜色 */
    private String color;
    /** 备注 */
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
