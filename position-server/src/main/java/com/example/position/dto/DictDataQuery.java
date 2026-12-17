package com.example.position.dto;

import lombok.Data;

/**
 * 字典数据查询参数
 */
@Data
public class DictDataQuery {

    /** 字典类型标识（精确查询） */
    private String dictType;

    /** 显示文本（模糊查询） */
    private String dictLabel;

    /** 字典值（模糊查询） */
    private String dictValue;

    /** 状态: 1正常 0停用 */
    private Integer status;

    private long pageNum = 1;

    private long pageSize = 10;
}
