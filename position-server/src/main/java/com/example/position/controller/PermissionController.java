package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.common.Result;
import com.example.position.dto.PermissionSaveRequest;
import com.example.position.entity.SysPermission;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.PermissionService;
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
 * 权限管理接口（菜单/按钮权限树维护，仅超级管理员可操作）
 */
@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;
    private final DataScopeHelper dataScopeHelper;

    /** 全部权限（含停用，前端自行组树） */
    @GetMapping
    public Result<List<SysPermission>> listAll(HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(permissionService.listAll());
    }

    /** 权限详情 */
    @GetMapping("/{id}")
    public Result<SysPermission> getPermission(@PathVariable Long id, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        return Result.ok(permissionService.getPermission(id));
    }

    /** 新增权限 */
    @PostMapping
    @OperLog(module = "权限管理", type = "新增", description = "新增权限")
    public Result<Void> createPermission(@Valid @RequestBody PermissionSaveRequest body,
                                         HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        body.setId(null);
        permissionService.savePermission(body);
        return Result.ok();
    }

    /** 修改权限 */
    @PutMapping("/{id}")
    @OperLog(module = "权限管理", type = "修改", description = "修改权限")
    public Result<Void> updatePermission(@PathVariable Long id,
                                         @Valid @RequestBody PermissionSaveRequest body,
                                         HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        body.setId(id);
        permissionService.savePermission(body);
        return Result.ok();
    }

    /** 删除权限 */
    @DeleteMapping("/{id}")
    @OperLog(module = "权限管理", type = "删除", description = "删除权限")
    public Result<Void> deletePermission(@PathVariable Long id, HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        permissionService.deletePermission(id);
        return Result.ok();
    }

    /** 启用 / 停用权限 */
    @PutMapping("/{id}/status")
    @OperLog(module = "权限管理", type = "修改", description = "修改权限状态")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status,
                                     HttpServletRequest httpRequest) {
        dataScopeHelper.requireAdmin(httpRequest);
        permissionService.changeStatus(id, status);
        return Result.ok();
    }
}
