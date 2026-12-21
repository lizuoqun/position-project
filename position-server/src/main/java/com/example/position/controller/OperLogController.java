package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.OperLogQuery;
import com.example.position.entity.SysOperLog;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.OperLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志查询接口
 */
@RestController
@RequestMapping("/oper-log")
@RequiredArgsConstructor
public class OperLogController {

    private final OperLogService operLogService;
    private final DataScopeHelper dataScopeHelper;

    /**
     * 分页查询操作日志（仅超级管理员可查看）
     */
    @GetMapping
    public Result<PageResult<SysOperLog>> page(OperLogQuery query, HttpServletRequest request) {
        dataScopeHelper.requireAdmin(request);
        return Result.ok(operLogService.page(query));
    }
}
