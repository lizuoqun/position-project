package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志
 */
@Data
@TableName("sys_oper_log")
public class SysOperLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String module;

    private String type;

    private String description;

    private String method;

    private String requestUrl;

    private Long userId;

    private String username;

    private String ip;

    private String userAgent;

    private String requestParam;

    /** 结果: 1成功 0失败 */
    private Integer status;

    private String errorMsg;

    private Integer costMs;

    private LocalDateTime operTime;

    @TableLogic
    private Integer deleted;
}
