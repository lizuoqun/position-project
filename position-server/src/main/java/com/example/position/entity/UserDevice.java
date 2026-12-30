package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户-设备绑定关系（数据权限核心）
 */
@Data
@TableName("user_device")
public class UserDevice {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long deviceId;

    /** 关系: 1拥有 2被授权查看 */
    private Integer relationType;

    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;

    public UserDevice() {
    }

    public UserDevice(Long userId, Long deviceId, Integer relationType) {
        this.userId = userId;
        this.deviceId = deviceId;
        this.relationType = relationType;
    }
}
