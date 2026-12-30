package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 统计角色标识占用数量（含已逻辑删除记录）
     * <p>sys_role 的唯一索引 uk_role_code 不区分 deleted，逻辑删除的角色标识仍被占用。</p>
     */
    @Select("SELECT COUNT(*) FROM sys_role WHERE role_code = #{roleCode} AND id <> #{excludeId}")
    long countRoleCodeIncludeDeleted(@Param("roleCode") String roleCode, @Param("excludeId") long excludeId);
}
