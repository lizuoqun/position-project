package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.LoginLogQuery;
import com.example.position.entity.SysLoginLog;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.LoginLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录日志查询接口
 */
@RestController
@RequestMapping("/login-log")
@RequiredArgsConstructor
public class LoginLogController {

    private final LoginLogService loginLogService;
    private final DataScopeHelper dataScopeHelper;

    /**
     * 分页查询登录日志（仅超级管理员可查看全部日志）
     */
    @GetMapping
    public Result<PageResult<SysLoginLog>> page(LoginLogQuery query, HttpServletRequest request) {
        dataScopeHelper.requireAdmin(request);
        return Result.ok(loginLogService.page(query));
    }
}
