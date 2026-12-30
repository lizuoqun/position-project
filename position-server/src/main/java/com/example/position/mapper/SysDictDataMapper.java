package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysDictData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysDictDataMapper extends BaseMapper<SysDictData> {

    /**
     * 统计字典值占用数量（含已逻辑删除记录）
     * <p>sys_dict_data 的唯一索引 uk_type_value(dict_type, dict_value) 不区分 deleted。</p>
     */
    @Select("SELECT COUNT(*) FROM sys_dict_data WHERE dict_type = #{dictType} "
            + "AND dict_value = #{dictValue} AND id <> #{excludeId}")
    long countTypeValueIncludeDeleted(@Param("dictType") String dictType,
                                      @Param("dictValue") String dictValue,
                                      @Param("excludeId") long excludeId);
}
