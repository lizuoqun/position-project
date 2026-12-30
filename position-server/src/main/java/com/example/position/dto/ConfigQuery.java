package com.example.position.dto;

import lombok.Data;

/**
 * 系统参数配置查询参数
 */
@Data
public class ConfigQuery {

    /** 配置键（模糊查询） */
    private String configKey;

    /** 配置名称（模糊查询） */
    private String configName;

    /** 配置分组（精确匹配） */
    private String configGroup;

    /** 状态: 1启用 0停用 */
    private Integer status;

    private long pageNum = 1;

    private long pageSize = 10;
}
