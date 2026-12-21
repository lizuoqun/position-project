package com.example.position.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.position.common.BusinessException;
import com.example.position.entity.SysRole;
import com.example.position.entity.SysUser;
import com.example.position.entity.SysUserRole;
import com.example.position.mapper.SysRoleMapper;
import com.example.position.mapper.SysUserRoleMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数据权限校验辅助：
 * <ul>
 *     <li>解析当前登录用户的数据范围（超级管理员 admin=true，普通用户 admin=false）</li>
 *     <li>管理端接口统一校验超级管理员角色</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class DataScopeHelper {

    /** 内置超级管理员角色标识 */
    public static final String SUPER_ADMIN = "SUPER_ADMIN";

    private final CurrentUserResolver currentUserResolver;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;

    /** 解析当前请求的数据范围（未登录抛出 401） */
    public DataScope requireScope(HttpServletRequest request) {
        SysUser user = currentUserResolver.requireCurrentUser(request);
        return new DataScope(user.getId(), isSuperAdmin(user.getId()));
    }

    /** 校验当前登录用户为超级管理员，否则抛出 403 */
    public DataScope requireAdmin(HttpServletRequest request) {
        DataScope scope = requireScope(request);
        if (!scope.admin()) {
            throw new BusinessException(403, "无权限访问，仅超级管理员可操作");
        }
        return scope;
    }

    /** 判断指定用户是否为超级管理员（拥有启用的 SUPER_ADMIN 角色） */
    public boolean isSuperAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        List<SysUserRole> relations = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (relations.isEmpty()) {
            return false;
        }
        Set<Long> roleIds = relations.stream().map(SysUserRole::getRoleId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        if (roleIds.isEmpty()) {
            return false;
        }
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        return roles.stream().anyMatch(r -> SUPER_ADMIN.equals(r.getRoleCode())
                && (r.getStatus() == null || r.getStatus() == 1));
    }
}
