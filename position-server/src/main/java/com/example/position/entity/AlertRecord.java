package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警记录
 */
@Data
@TableName("alert_record")
public class AlertRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ruleId;

    private Long userId;

    private Long deviceId;

    /** 设备编号（冗余） */
    private String deviceNo;

    /** 告警类型：1离线 2超速 3越界 4静止超时 5低电量 */
    private Integer alertType;

    private String alertContent;

    private BigDecimal lng;

    private BigDecimal lat;

    /** 处理状态：0未处理 1已处理 2已忽略 */
    private Integer handleStatus;

    private Long handleUser;

    /** 处理信息（处理人填写的说明） */
    private String handleRemark;

    private LocalDateTime handleTime;

    private LocalDateTime alertTime;

    /** 恢复时间（告警条件解除时回填，为空表示仍未恢复） */
    private LocalDateTime recoverTime;

    @TableLogic
    private Integer deleted;
}
