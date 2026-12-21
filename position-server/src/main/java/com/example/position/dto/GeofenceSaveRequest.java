package com.example.position.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 围栏新增/修改请求
 */
@Data
public class GeofenceSaveRequest {

    /** 修改时传入的围栏 ID */
    private Long id;

    @NotBlank(message = "围栏名称不能为空")
    @Size(max = 128, message = "围栏名称最多128字符")
    private String fenceName;

    @NotNull(message = "所属用户不能为空")
    private Long userId;

    /** 类型：1圆形 2多边形 */
    @NotNull(message = "围栏类型不能为空")
    @Min(value = 1, message = "围栏类型只能为 1(圆形) 或 2(多边形)")
    @Max(value = 2, message = "围栏类型只能为 1(圆形) 或 2(多边形)")
    private Integer fenceType;

    /** 圆心经度（圆形必填） */
    private BigDecimal centerLng;

    /** 圆心纬度（圆形必填） */
    private BigDecimal centerLat;

    /** 半径，米（圆形必填，必须 > 0） */
    private Integer radius;

    /** 顶点坐标 JSON 数组（多边形必填） */
    @Size(max = 4000, message = "顶点坐标过长")
    private String points;

    /** 告警：1进入 2离开 3进出都告警 */
    @NotNull(message = "告警方式不能为空")
    @Min(value = 1, message = "告警方式只能为 1(进入)、2(离开)、3(进出都告警)")
    @Max(value = 3, message = "告警方式只能为 1(进入)、2(离开)、3(进出都告警)")
    private Integer alertType;

    /** 状态：1启用 0停用 */
    private Integer status;

    /** 围栏颜色（十六进制，默认 #409EFF） */
    @Size(max = 20, message = "颜色值最多20字符")
    private String color;

    /** 备注 */
    @Size(max = 500, message = "备注最多500字符")
    private String remark;
}
