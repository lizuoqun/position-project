package com.example.position.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备分组对外展示对象
 */
@Data
public class DeviceGroupVO {

    private Long id;
    private String groupName;
    private Long ownerId;
    private String ownerName;
    private Long parentId;
    private Integer sort;
    /** 直属设备数量 */
    private Long deviceCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
