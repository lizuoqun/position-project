package com.example.position.dto;

import lombok.Data;

/**
 * 字典类型查询参数
 */
@Data
public class DictTypeQuery {

    /** 字典名称（模糊查询） */
    private String dictName;

    /** 字典类型标识（模糊查询） */
    private String dictType;

    /** 状态: 1正常 0停用 */
    private Integer status;

    private long pageNum = 1;

    private long pageSize = 10;
}
