package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志（含登录、登出、被顶下线事件）
 */
@Data
@TableName("sys_login_log")
public class SysLoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    private String ip;

    private String userAgent;

    /** 事件: 1登录 2登出 3被顶下线 */
    private Integer eventType;

    /** 结果: 1成功 0失败 */
    private Integer status;

    private String msg;

    /** 登录接口耗时(毫秒)，仅登录事件记录 */
    private Integer costMs;

    private LocalDateTime loginTime;

    @TableLogic
    private Integer deleted;
}
