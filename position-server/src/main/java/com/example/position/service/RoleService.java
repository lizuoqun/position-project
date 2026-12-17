package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.RoleAssignRequest;
import com.example.position.dto.RoleQuery;
import com.example.position.dto.RoleSaveRequest;
import com.example.position.entity.SysPermission;
import com.example.position.entity.SysRole;
import com.example.position.entity.SysRolePermission;
import com.example.position.entity.SysUserRole;
import com.example.position.mapper.SysPermissionMapper;
import com.example.position.mapper.SysRoleMapper;
import com.example.position.mapper.SysRolePermissionMapper;
import com.example.position.mapper.SysUserRoleMapper;
import com.example.position.vo.RoleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色管理服务：角色 CRUD、启停用、分配权限、分配用户
 */
@Service
@RequiredArgsConstructor
public class RoleService {

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserRoleMapper userRoleMapper;

    /** 内置超级管理员标识，禁止删除/停用/改标识，防止系统无超级管理员 */
    private static final String SUPER_ADMIN = "SUPER_ADMIN";

    /** 分页查询角色 */
    public PageResult<RoleVO> pageRoles(RoleQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>()
                .like(StringUtils.hasText(query.getRoleName()), SysRole::getRoleName, query.getRoleName())
                .like(StringUtils.hasText(query.getRoleCode()), SysRole::getRoleCode, query.getRoleCode())
                .eq(query.getStatus() != null, SysRole::getStatus, query.getStatus())
                .orderByAsc(SysRole::getSort)
                .orderByAsc(SysRole::getId);

        Page<SysRole> page = roleMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return new PageResult<>(
                page.getRecords().stream().map(RoleVO::from).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /** 全部角色（供下拉框选择） */
    public List<RoleVO> listAll() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getStatus, 1)
                        .orderByAsc(SysRole::getSort)
                        .orderByAsc(SysRole::getId))
                .stream().map(RoleVO::from).toList();
    }

    /** 角色详情 */
    public RoleVO getRole(Long id) {
        return RoleVO.from(requireRole(id));
    }

    /** 新增或修改角色 */
    @Transactional(rollbackFor = Exception.class)
    public void saveRole(RoleSaveRequest req) {
        String roleCode = req.getRoleCode().trim().toUpperCase();
        String roleName = req.getRoleName().trim();

        // 唯一性校验
        Long count = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode)
                .ne(req.getId() != null, SysRole::getId, req.getId()));
        if (count != null && count > 0) {
            throw new BusinessException("角色标识已存在：" + roleCode);
        }

        if (req.getId() == null) {
            SysRole entity = new SysRole();
            applyCommonFields(entity, roleName, roleCode, req);
            entity.setStatus(req.getStatus() == null ? 1 : req.getStatus());
            roleMapper.insert(entity);
            return;
        }

        SysRole existing = requireRole(req.getId());
        if (SUPER_ADMIN.equals(existing.getRoleCode()) && !SUPER_ADMIN.equals(roleCode)) {
            throw new BusinessException("内置超级管理员角色不允许修改标识");
        }
        SysRole entity = new SysRole();
        entity.setId(req.getId());
        applyCommonFields(entity, roleName, roleCode, req);
        entity.setStatus(req.getStatus() == null ? existing.getStatus() : req.getStatus());
        roleMapper.updateById(entity);
    }

    /** 删除角色；内置超管禁止删除；删除时清理其权限/用户关联 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id) {
        SysRole role = requireRole(id);
        if (SUPER_ADMIN.equals(role.getRoleCode())) {
            throw new BusinessException("内置超级管理员角色不允许删除");
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, id));
        roleMapper.deleteById(id);
    }

    /** 启用/停用角色；内置超管禁止停用 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值只能为 1(正常) 或 0(停用)");
        }
        SysRole role = requireRole(id);
        if (SUPER_ADMIN.equals(role.getRoleCode()) && status == 0) {
            throw new BusinessException("内置超级管理员角色不允许停用");
        }
        roleMapper.update(null, new LambdaUpdateWrapper<SysRole>()
                .eq(SysRole::getId, id)
                .set(SysRole::getStatus, status));
    }

    /** 权限树（全部启用的权限，按 parent/sort 排序，前端自行组树） */
    public List<SysPermission> listPermissions() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getStatus, 1)
                .orderByAsc(SysPermission::getParentId)
                .orderByAsc(SysPermission::getSort)
                .orderByAsc(SysPermission::getId));
    }

    /** 角色已分配的权限ID列表 */
    public List<Long> getPermissionIds(Long roleId) {
        requireRole(roleId);
        return rolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, roleId))
                .stream().map(SysRolePermission::getPermissionId).toList();
    }

    /** 分配权限（全量覆盖） */
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long roleId, RoleAssignRequest req) {
        requireRole(roleId);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        insertBatchPermissions(roleId, req.getIds());
    }

    /** 角色已分配的用户ID列表 */
    public List<Long> getUserIds(Long roleId) {
        requireRole(roleId);
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getRoleId, roleId))
                .stream().map(SysUserRole::getUserId).toList();
    }

    /** 分配用户（全量覆盖：先删该角色所有用户关联，再插入） */
    @Transactional(rollbackFor = Exception.class)
    public void assignUsers(Long roleId, RoleAssignRequest req) {
        requireRole(roleId);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, roleId));
        Set<Long> distinct = new HashSet<>(req.getIds() == null ? List.of() : req.getIds());
        for (Long userId : distinct) {
            userRoleMapper.insert(new SysUserRole(userId, roleId));
        }
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private void insertBatchPermissions(Long roleId, List<Long> ids) {
        Set<Long> distinct = new HashSet<>(ids == null ? List.of() : ids);
        for (Long permissionId : distinct) {
            rolePermissionMapper.insert(new SysRolePermission(roleId, permissionId));
        }
    }

    private SysRole requireRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }
        return role;
    }

    private void applyCommonFields(SysRole entity, String roleName, String roleCode, RoleSaveRequest req) {
        entity.setRoleName(roleName);
        entity.setRoleCode(roleCode);
        entity.setSort(req.getSort() == null ? 0 : req.getSort());
        entity.setRemark(trimToNull(req.getRemark()));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) return 10;
        return Math.min(pageSize, 100);
    }
}
