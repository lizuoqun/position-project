package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysDictType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysDictTypeMapper extends BaseMapper<SysDictType> {

    /**
     * 统计字典类型标识占用数量（含已逻辑删除记录）
     * <p>sys_dict_type 的唯一索引 uk_dict_type 不区分 deleted，逻辑删除的标识仍被占用。</p>
     */
    @Select("SELECT COUNT(*) FROM sys_dict_type WHERE dict_type = #{dictType} AND id <> #{excludeId}")
    long countDictTypeIncludeDeleted(@Param("dictType") String dictType, @Param("excludeId") long excludeId);
}
