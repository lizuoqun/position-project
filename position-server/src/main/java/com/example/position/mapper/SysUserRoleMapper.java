package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysUserRole;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 绑定用户与角色：不存在则插入，已存在（含逻辑删除）则恢复为正常状态
     * <p>唯一索引 uk_user_role(user_id, role_id) 不区分 deleted，逻辑删除后重新绑定需复用原记录。</p>
     */
    @Insert("INSERT INTO sys_user_role (user_id, role_id, deleted) VALUES (#{userId}, #{roleId}, 0) "
            + "ON DUPLICATE KEY UPDATE deleted = 0")
    int bind(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
