package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.position.common.BusinessException;
import com.example.position.dto.PermissionSaveRequest;
import com.example.position.entity.SysPermission;
import com.example.position.entity.SysRolePermission;
import com.example.position.mapper.SysPermissionMapper;
import com.example.position.mapper.SysRolePermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 权限管理服务：权限（菜单/按钮）的增删改查、启停用
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;

    /** 全部权限（含停用，管理页使用），按父子、排序、ID 排序，前端自行组树 */
    public List<SysPermission> listAll() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getParentId)
                .orderByAsc(SysPermission::getSort)
                .orderByAsc(SysPermission::getId));
    }

    /** 权限详情 */
    public SysPermission getPermission(Long id) {
        return requirePermission(id);
    }

    /** 新增或修改权限 */
    @Transactional(rollbackFor = Exception.class)
    public void savePermission(PermissionSaveRequest req) {
        String permName = req.getPermName().trim();
        Integer permType = req.getPermType();
        if (permType == null || permType < 1 || permType > 3) {
            throw new BusinessException("权限类型只能为 1(目录)、2(菜单)、3(按钮)");
        }

        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        validateParent(req.getId(), parentId);

        String permCode = trimToNull(req.getPermCode());
        if (permCode != null) {
            Long duplicated = permissionMapper.selectCount(new LambdaQueryWrapper<SysPermission>()
                    .eq(SysPermission::getPermCode, permCode)
                    .ne(req.getId() != null, SysPermission::getId, req.getId()));
            if (duplicated != null && duplicated > 0) {
                throw new BusinessException("权限标识已存在：" + permCode);
            }
        }

        if (req.getId() == null) {
            SysPermission entity = new SysPermission();
            entity.setParentId(parentId);
            entity.setPermName(permName);
            entity.setPermType(permType);
            entity.setPermCode(permCode);
            entity.setPath(trimToNull(req.getPath()));
            entity.setComponent(trimToNull(req.getComponent()));
            entity.setIcon(trimToNull(req.getIcon()));
            entity.setSort(req.getSort() == null ? 0 : req.getSort());
            entity.setVisible(req.getVisible() == null ? 1 : req.getVisible());
            entity.setStatus(req.getStatus() == null ? 1 : req.getStatus());
            permissionMapper.insert(entity);
            return;
        }

        requirePermission(req.getId());
        // 使用 UpdateWrapper 显式 set，保证可空字段能被清空（null 也要写回）
        permissionMapper.update(null, new LambdaUpdateWrapper<SysPermission>()
                .eq(SysPermission::getId, req.getId())
                .set(SysPermission::getParentId, parentId)
                .set(SysPermission::getPermName, permName)
                .set(SysPermission::getPermType, permType)
                .set(SysPermission::getPermCode, permCode)
                .set(SysPermission::getPath, trimToNull(req.getPath()))
                .set(SysPermission::getComponent, trimToNull(req.getComponent()))
                .set(SysPermission::getIcon, trimToNull(req.getIcon()))
                .set(SysPermission::getSort, req.getSort() == null ? 0 : req.getSort())
                .set(SysPermission::getVisible, req.getVisible() == null ? 1 : req.getVisible())
                .set(SysPermission::getStatus, req.getStatus() == null ? 1 : req.getStatus()));
    }

    /** 删除权限：存在子权限时拒绝；删除时清理角色-权限关联 */
    @Transactional(rollbackFor = Exception.class)
    public void deletePermission(Long id) {
        requirePermission(id);
        Long children = permissionMapper.selectCount(new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getParentId, id));
        if (children != null && children > 0) {
            throw new BusinessException("该权限下存在子权限，请先删除子权限");
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getPermissionId, id));
        permissionMapper.deleteById(id);
    }

    /** 启用/停用权限 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值只能为 1(正常) 或 0(停用)");
        }
        requirePermission(id);
        permissionMapper.update(null, new LambdaUpdateWrapper<SysPermission>()
                .eq(SysPermission::getId, id)
                .set(SysPermission::getStatus, status));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private SysPermission requirePermission(Long id) {
        SysPermission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException(404, "权限不存在");
        }
        return permission;
    }

    /**
     * 校验上级权限：
     * 1) 非顶级时上级必须存在；
     * 2) 修改时上级不能是自己或自己的子孙（防止出现环）
     */
    private void validateParent(Long selfId, Long parentId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        if (selfId != null && selfId.equals(parentId)) {
            throw new BusinessException("上级权限不能是自己");
        }
        SysPermission parent = permissionMapper.selectById(parentId);
        if (parent == null) {
            throw new BusinessException("上级权限不存在");
        }
        if (selfId == null) {
            return;
        }
        // 从新的上级向上回溯，若遇到自己则说明把父级设成了自己的子孙，会成环
        Long cursor = parentId;
        int guard = 0;
        while (cursor != null && cursor != 0L && guard++ < 1000) {
            if (selfId.equals(cursor)) {
                throw new BusinessException("上级权限不能是自己的子级");
            }
            SysPermission node = permissionMapper.selectById(cursor);
            if (node == null) {
                break;
            }
            cursor = node.getParentId();
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
