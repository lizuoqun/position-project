package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备分组
 */
@Data
@TableName("device_group")
public class DeviceGroup {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String groupName;

    private Long ownerId;

    /** 父分组ID, 0为顶级 */
    private Long parentId;

    private Integer sort;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
