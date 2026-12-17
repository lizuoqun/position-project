package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.ProfileUpdateRequest;
import com.example.position.dto.ResetPasswordRequest;
import com.example.position.dto.UserQuery;
import com.example.position.dto.UserSaveRequest;
import com.example.position.entity.SysUser;
import com.example.position.security.CurrentUserResolver;
import com.example.position.service.UserService;
import com.example.position.vo.UserVO;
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

/**
 * 用户管理接口
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CurrentUserResolver currentUserResolver;

    /** 当前登录用户个人信息 */
    @GetMapping("/profile")
    public Result<UserVO> getProfile(HttpServletRequest request) {
        SysUser current = currentUserResolver.requireCurrentUser(request);
        return Result.ok(userService.getUser(current.getId()));
    }

    /** 修改当前登录用户个人信息（昵称/手机号/邮箱/头像） */
    @PutMapping("/profile")
    public Result<UserVO> updateProfile(HttpServletRequest request,
                                        @Valid @RequestBody ProfileUpdateRequest profileRequest) {
        SysUser current = currentUserResolver.requireCurrentUser(request);
        userService.updateProfile(current.getId(), profileRequest);
        return Result.ok(userService.getUser(current.getId()));
    }

    /** 分页查询用户 */
    @GetMapping
    public Result<PageResult<UserVO>> pageUsers(UserQuery query) {
        return Result.ok(userService.pageUsers(query));
    }

    /** 用户详情 */
    @GetMapping("/{id}")
    public Result<UserVO> getUser(@PathVariable Long id) {
        return Result.ok(userService.getUser(id));
    }

    /** 新增用户 */
    @PostMapping
    public Result<Void> createUser(@Valid @RequestBody UserSaveRequest request) {
        request.setId(null);
        userService.saveUser(request);
        return Result.ok();
    }

    /** 修改用户 */
    @PutMapping("/{id}")
    public Result<Void> updateUser(@PathVariable Long id, @Valid @RequestBody UserSaveRequest request) {
        request.setId(id);
        userService.saveUser(request);
        return Result.ok();
    }

    /** 删除用户（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.ok();
    }

    /** 启用 / 禁用用户 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.changeStatus(id, status);
        return Result.ok();
    }

    /** 重置密码 */
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request.getPassword());
        return Result.ok();
    }
}
