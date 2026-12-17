package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.RoleAssignRequest;
import com.example.position.dto.RoleQuery;
import com.example.position.dto.RoleSaveRequest;
import com.example.position.entity.SysPermission;
import com.example.position.service.RoleService;
import com.example.position.vo.RoleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口
 */
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    /** 分页查询角色 */
    @GetMapping
    public Result<PageResult<RoleVO>> pageRoles(RoleQuery query) {
        return Result.ok(roleService.pageRoles(query));
    }

    /** 全部启用角色（供下拉框） */
    @GetMapping("/all")
    public Result<List<RoleVO>> listAll() {
        return Result.ok(roleService.listAll());
    }

    /** 权限树节点（全部启用的权限） */
    @GetMapping("/perm-tree")
    public Result<List<SysPermission>> listPermissions() {
        return Result.ok(roleService.listPermissions());
    }

    /** 角色详情 */
    @GetMapping("/{id}")
    public Result<RoleVO> getRole(@PathVariable Long id) {
        return Result.ok(roleService.getRole(id));
    }

    /** 新增角色 */
    @PostMapping
    public Result<Void> createRole(@Valid @RequestBody RoleSaveRequest request) {
        request.setId(null);
        roleService.saveRole(request);
        return Result.ok();
    }

    /** 修改角色 */
    @PutMapping("/{id}")
    public Result<Void> updateRole(@PathVariable Long id, @Valid @RequestBody RoleSaveRequest request) {
        request.setId(id);
        roleService.saveRole(request);
        return Result.ok();
    }

    /** 删除角色 */
    @DeleteMapping("/{id}")
    public Result<Void> deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
        return Result.ok();
    }

    /** 启用 / 停用角色 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        roleService.changeStatus(id, status);
        return Result.ok();
    }

    /** 角色已分配的权限ID列表 */
    @GetMapping("/{id}/permissions")
    public Result<List<Long>> getPermissionIds(@PathVariable Long id) {
        return Result.ok(roleService.getPermissionIds(id));
    }

    /** 分配权限（全量覆盖） */
    @PutMapping("/{id}/permissions")
    public Result<Void> assignPermissions(@PathVariable Long id, @RequestBody RoleAssignRequest request) {
        roleService.assignPermissions(id, request);
        return Result.ok();
    }

    /** 角色已分配的用户ID列表 */
    @GetMapping("/{id}/users")
    public Result<List<Long>> getUserIds(@PathVariable Long id) {
        return Result.ok(roleService.getUserIds(id));
    }

    /** 分配用户（全量覆盖） */
    @PutMapping("/{id}/users")
    public Result<Void> assignUsers(@PathVariable Long id, @RequestBody RoleAssignRequest request) {
        roleService.assignUsers(id, request);
        return Result.ok();
    }
}
