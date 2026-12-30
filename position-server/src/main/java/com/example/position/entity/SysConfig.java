package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统参数配置（运行期可动态调整的内部参数，代码按 configKey 读取）
 */
@Data
@TableName("sys_config")
public class SysConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 配置键（唯一，如 login.max-fail-count） */
    private String configKey;

    /** 配置名称（如 登录失败锁定次数） */
    private String configName;

    /** 配置值（统一存字符串，读取时按 valueType 转换） */
    private String configValue;

    /** 值类型: STRING / NUMBER / BOOLEAN / JSON */
    private String valueType;

    /** 配置分组（如 登录安全 / 页面刷新 / 设备上报 / 告警 / 系统） */
    private String configGroup;

    /** 是否内置配置: 1是（配置键不可改、不可删） 0否 */
    private Integer isSystem;

    /** 状态: 1启用 0停用（停用后代码读取走默认值） */
    private Integer status;

    /** 备注说明 */
    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
