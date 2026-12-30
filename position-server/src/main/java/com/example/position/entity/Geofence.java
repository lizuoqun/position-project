package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 电子围栏
 */
@Data
@TableName("geofence")
public class Geofence {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String fenceName;

    private Long userId;

    /** 类型：1圆形 2多边形 */
    private Integer fenceType;

    /** 圆心经度（圆形） */
    private BigDecimal centerLng;

    /** 圆心纬度（圆形） */
    private BigDecimal centerLat;

    /** 半径，米（圆形） */
    private Integer radius;

    /** 顶点坐标 JSON 数组（多边形） */
    private String points;

    /** 告警：1进入 2离开 3进出都告警 */
    private Integer alertType;

    /** 状态：1启用 0停用 */
    private Integer status;

    /** 围栏颜色，默认 Element Plus 主题色 */
    private String color;

    /** 备注 */
    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
