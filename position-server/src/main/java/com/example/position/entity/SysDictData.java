package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 字典数据（一条记录 = 一个"魔法值 → 中文"映射）
 */
@Data
@TableName("sys_dict_data")
public class SysDictData {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 字典类型(关联 sys_dict_type.dict_type) */
    private String dictType;

    /** 字典值(即魔法值, 如 1) */
    private String dictValue;

    /** 显示文本(中文, 如 在线) */
    private String dictLabel;

    /** 显示排序 */
    private Integer dictSort;

    /** 样式类(如 success/danger/warning, 前端标签着色) */
    private String cssClass;

    /** 是否默认: 1是 0否 */
    private Integer isDefault;

    /** 状态: 1正常 0停用 */
    private Integer status;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
