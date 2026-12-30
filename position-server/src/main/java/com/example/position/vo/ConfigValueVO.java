package com.example.position.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 按配置键读取到的配置值（供业务代码 / 前端动态读取参数）
 */
@Data
@AllArgsConstructor
public class ConfigValueVO {

    /** 配置键 */
    private String configKey;

    /** 配置值（字符串形式） */
    private String configValue;

    /** 值类型: STRING / NUMBER / BOOLEAN / JSON */
    private String valueType;
}
