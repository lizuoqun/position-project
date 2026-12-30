package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警规则
 */
@Data
@TableName("alert_rule")
public class AlertRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String ruleName;

    /** 类型：1离线 2超速 3越界 4静止超时 5低电量 */
    private Integer alertType;

    /** 阈值（速度 km/h 或电量 %） */
    private BigDecimal threshold;

    /** 范围：1全部设备 2指定设备 */
    private Integer deviceScope;

    /** 指定设备 ID 列表 JSON */
    private String deviceIds;

    /** 通知方式：station,sms,email */
    private String noticeWay;

    /** 状态：1启用 0停用 */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
