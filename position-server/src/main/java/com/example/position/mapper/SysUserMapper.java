package com.example.position.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.position.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 统计账号占用数量（含已逻辑删除记录）
     * <p>sys_user 的唯一索引 uk_username 不区分 deleted，逻辑删除的账号仍被占用。</p>
     */
    @Select("SELECT COUNT(*) FROM sys_user WHERE username = #{username}")
    long countUsernameIncludeDeleted(@Param("username") String username);

    /**
     * 统计手机号占用数量（含已逻辑删除记录）
     * <p>sys_user 的唯一索引 uk_phone 不区分 deleted，逻辑删除的手机号仍被占用。</p>
     */
    @Select("SELECT COUNT(*) FROM sys_user WHERE phone = #{phone}")
    long countPhoneIncludeDeleted(@Param("phone") String phone);
}
