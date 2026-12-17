package com.example.position.controller;

import com.example.position.common.Result;
import com.example.position.dto.PermissionSaveRequest;
import com.example.position.entity.SysPermission;
import com.example.position.service.PermissionService;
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
 * 权限管理接口（菜单/按钮权限树维护）
 */
@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    /** 全部权限（含停用，前端自行组树） */
    @GetMapping
    public Result<List<SysPermission>> listAll() {
        return Result.ok(permissionService.listAll());
    }

    /** 权限详情 */
    @GetMapping("/{id}")
    public Result<SysPermission> getPermission(@PathVariable Long id) {
        return Result.ok(permissionService.getPermission(id));
    }

    /** 新增权限 */
    @PostMapping
    public Result<Void> createPermission(@Valid @RequestBody PermissionSaveRequest request) {
        request.setId(null);
        permissionService.savePermission(request);
        return Result.ok();
    }

    /** 修改权限 */
    @PutMapping("/{id}")
    public Result<Void> updatePermission(@PathVariable Long id, @Valid @RequestBody PermissionSaveRequest request) {
        request.setId(id);
        permissionService.savePermission(request);
        return Result.ok();
    }

    /** 删除权限 */
    @DeleteMapping("/{id}")
    public Result<Void> deletePermission(@PathVariable Long id) {
        permissionService.deletePermission(id);
        return Result.ok();
    }

    /** 启用 / 停用权限 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        permissionService.changeStatus(id, status);
        return Result.ok();
    }
}
