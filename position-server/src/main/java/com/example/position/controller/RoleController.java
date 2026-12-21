package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.RoleAssignRequest;
import com.example.position.dto.RoleQuery;
import com.example.position.dto.RoleSaveRequest;
import com.example.position.entity.SysPermission;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.RoleService;
import com.example.position.vo.RoleVO;
import jakarta.servlet.http.HttpServletRequest;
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
 * 角色管理接口（仅超级管理员可操作）
 */
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;
    private final DataScopeHelper dataScopeHelper;

    /** 分页查询角色 */
    @GetMapping
    public Result<PageResult<RoleVO>> pageRoles(RoleQuery query, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(roleService.pageRoles(query));
    }

    /** 全部启用角色（供下拉框） */
    @GetMapping("/all")
    public Result<List<RoleVO>> listAll(HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(roleService.listAll());
    }

    /** 权限树节点（全部启用的权限） */
    @GetMapping("/perm-tree")
    public Result<List<SysPermission>> listPermissions(HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(roleService.listPermissions());
    }

    /** 角色详情 */
    @GetMapping("/{id}")
    public Result<RoleVO> getRole(@PathVariable Long id, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(roleService.getRole(id));
    }

    /** 新增角色 */
    @PostMapping
    @OperLog(module = "角色管理", type = "新增", description = "新增角色")
    public Result<Void> createRole(@Valid @RequestBody RoleSaveRequest body, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        body.setId(null);
        roleService.saveRole(body);
        return Result.ok();
    }

    /** 修改角色 */
    @PutMapping("/{id}")
    @OperLog(module = "角色管理", type = "修改", description = "修改角色")
    public Result<Void> updateRole(@PathVariable Long id, @Valid @RequestBody RoleSaveRequest body,
                                   HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        body.setId(id);
        roleService.saveRole(body);
        return Result.ok();
    }

    /** 删除角色 */
    @DeleteMapping("/{id}")
    @OperLog(module = "角色管理", type = "删除", description = "删除角色")
    public Result<Void> deleteRole(@PathVariable Long id, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        roleService.deleteRole(id);
        return Result.ok();
    }

    /** 启用 / 停用角色 */
    @PutMapping("/{id}/status")
    @OperLog(module = "角色管理", type = "修改", description = "修改角色状态")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status,
                                     HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        roleService.changeStatus(id, status);
        return Result.ok();
    }

    /** 角色已分配的权限ID列表 */
    @GetMapping("/{id}/permissions")
    public Result<List<Long>> getPermissionIds(@PathVariable Long id, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(roleService.getPermissionIds(id));
    }

    /** 分配权限（全量覆盖） */
    @PutMapping("/{id}/permissions")
    @OperLog(module = "角色管理", type = "授权", description = "分配角色权限")
    public Result<Void> assignPermissions(@PathVariable Long id,
                                          @RequestBody RoleAssignRequest body,
                                          HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        roleService.assignPermissions(id, body);
        return Result.ok();
    }

    /** 角色已分配的用户ID列表 */
    @GetMapping("/{id}/users")
    public Result<List<Long>> getUserIds(@PathVariable Long id, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(roleService.getUserIds(id));
    }

    /** 分配用户（全量覆盖） */
    @PutMapping("/{id}/users")
    @OperLog(module = "角色管理", type = "授权", description = "分配角色用户")
    public Result<Void> assignUsers(@PathVariable Long id,
                                    @RequestBody RoleAssignRequest body,
                                    HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        roleService.assignUsers(id, body);
        return Result.ok();
    }
}
