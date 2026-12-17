package com.example.position.dto;

import lombok.Data;

/**
 * 设备管理查询参数
 */
@Data
public class DeviceQuery {

    /** 关键字（设备编号 / 名称 / IMEI / SIM卡号 模糊匹配） */
    private String keyword;

    /** 状态: 0离线 1在线 2故障 3停用 */
    private Integer status;

    /** 分组ID */
    private Long groupId;

    /** 所属用户ID */
    private Long ownerId;

    private long pageNum = 1;

    private long pageSize = 10;
}
