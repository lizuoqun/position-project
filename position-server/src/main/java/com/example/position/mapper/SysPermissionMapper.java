package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 查询用户拥有的全部权限标识：用户 → 启用角色 → 角色权限 → 启用权限（均过滤逻辑删除）
     */
    @Select("SELECT DISTINCT p.perm_code FROM sys_permission p "
            + "JOIN sys_role_permission rp ON rp.permission_id = p.id AND rp.deleted = 0 "
            + "JOIN sys_role r ON r.id = rp.role_id AND r.deleted = 0 AND r.status = 1 "
            + "JOIN sys_user_role ur ON ur.role_id = r.id AND ur.deleted = 0 "
            + "WHERE ur.user_id = #{userId} AND p.deleted = 0 AND p.status = 1 "
            + "AND p.perm_code IS NOT NULL AND p.perm_code <> '' "
            + "ORDER BY p.perm_code")
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);

    /** 查询全部启用权限的权限标识（超级管理员使用） */
    @Select("SELECT DISTINCT perm_code FROM sys_permission "
            + "WHERE deleted = 0 AND status = 1 AND perm_code IS NOT NULL AND perm_code <> '' "
            + "ORDER BY perm_code")
    List<String> selectEnabledPermCodes();
}
