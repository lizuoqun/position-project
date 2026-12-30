package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysRolePermission;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {

    /**
     * 绑定角色与权限：不存在则插入，已存在（含逻辑删除）则恢复为正常状态
     * <p>唯一索引 uk_role_perm(role_id, permission_id) 不区分 deleted，逻辑删除后重新绑定需复用原记录。</p>
     */
    @Insert("INSERT INTO sys_role_permission (role_id, permission_id, deleted) VALUES (#{roleId}, #{permissionId}, 0) "
            + "ON DUPLICATE KEY UPDATE deleted = 0")
    int bind(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);
}
