package com.example.position.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.position.common.BusinessException;
import com.example.position.entity.SysRole;
import com.example.position.entity.SysUser;
import com.example.position.entity.SysUserRole;
import com.example.position.mapper.SysPermissionMapper;
import com.example.position.mapper.SysRoleMapper;
import com.example.position.mapper.SysUserRoleMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数据权限与接口权限校验辅助：
 * <ul>
 *     <li>解析当前登录用户的数据范围（超级管理员 admin=true，普通用户 admin=false）</li>
 *     <li>解析用户权限标识（角色 → 权限，实时计算）并校验接口所需 permCode</li>
 * </ul>
 * 当前请求内的用户、数据范围、权限标识均缓存到 request attribute，避免同一请求重复查库。
 */
@Component
@RequiredArgsConstructor
public class DataScopeHelper {

    /** 内置超级管理员角色标识 */
    public static final String SUPER_ADMIN = "SUPER_ADMIN";

    private static final String ATTR_SCOPE = DataScopeHelper.class.getName() + ".dataScope";
    private static final String ATTR_PERM_CODES = DataScopeHelper.class.getName() + ".permCodes";

    private final CurrentUserResolver currentUserResolver;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    /** 解析当前请求的数据范围（未登录抛出 401） */
    public DataScope requireScope(HttpServletRequest request) {
        SysUser user = currentUserResolver.requireCurrentUser(request);
        Object cached = request.getAttribute(ATTR_SCOPE);
        if (cached instanceof DataScope scope && Objects.equals(scope.userId(), user.getId())) {
            return scope;
        }
        DataScope scope = new DataScope(user.getId(), isSuperAdmin(user.getId()));
        request.setAttribute(ATTR_SCOPE, scope);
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
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (roleIds.isEmpty()) {
            return false;
        }
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        return roles.stream().anyMatch(r -> SUPER_ADMIN.equals(r.getRoleCode())
                && (r.getStatus() == null || r.getStatus() == 1));
    }

    /**
     * 查询用户权限标识列表（登录/会话校验返回给前端）：超级管理员返回全部启用权限标识，
     * 普通用户返回其启用角色下的启用权限标识
     */
    public List<String> listPermCodes(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        if (isSuperAdmin(userId)) {
            return permissionMapper.selectEnabledPermCodes();
        }
        return permissionMapper.selectPermCodesByUserId(userId);
    }

    /**
     * 校验当前用户拥有任一所需权限标识：超级管理员直接放行，否则比对实时权限集合，缺少权限抛出 403
     */
    public void requireAnyPermission(HttpServletRequest request, SysUser user, String... permCodes) {
        if (permCodes == null || permCodes.length == 0) {
            return;
        }
        DataScope scope = requireScope(request);
        if (scope.admin()) {
            return;
        }
        Set<String> owned = resolvePermCodes(request, user.getId());
        for (String code : permCodes) {
            if (code != null && !code.isBlank() && owned.contains(code.trim())) {
                return;
            }
        }
        throw new BusinessException(403, "无权限访问，缺少操作权限：" + String.join(" 或 ", permCodes));
    }

    /** 当前请求内缓存用户的权限集合 */
    private Set<String> resolvePermCodes(HttpServletRequest request, Long userId) {
        Object cached = request.getAttribute(ATTR_PERM_CODES);
        if (cached instanceof Set<?> cachedSet) {
            @SuppressWarnings("unchecked")
            Set<String> codes = (Set<String>) cachedSet;
            return codes;
        }
        Set<String> codes = new LinkedHashSet<>(permissionMapper.selectPermCodesByUserId(userId));
        request.setAttribute(ATTR_PERM_CODES, codes);
        return codes;
    }
}
