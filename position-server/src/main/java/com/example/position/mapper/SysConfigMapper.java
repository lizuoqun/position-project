package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysConfigMapper extends BaseMapper<SysConfig> {

    /**
     * 统计配置键占用数量（含已逻辑删除记录）
     * <p>sys_config 的唯一索引 uk_config_key 不区分 deleted，逻辑删除的配置键仍被占用。</p>
     */
    @Select("SELECT COUNT(*) FROM sys_config WHERE config_key = #{configKey} AND id <> #{excludeId}")
    long countConfigKeyIncludeDeleted(@Param("configKey") String configKey, @Param("excludeId") long excludeId);
}
