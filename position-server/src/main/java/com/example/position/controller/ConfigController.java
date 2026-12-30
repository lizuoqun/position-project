package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.annotation.RequirePerm;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.ConfigQuery;
import com.example.position.dto.ConfigSaveRequest;
import com.example.position.entity.SysConfig;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.ConfigService;
import com.example.position.vo.ConfigValueVO;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统参数配置接口
 * <p>管理端：/config 的增删改查（仅超级管理员）</p>
 * <p>读取端：/config/value/{configKey} 按配置键读取启用值（登录用户即可）</p>
 */
@RestController
@RequestMapping("/config")
@RequiredArgsConstructor
public class ConfigController {

    private final ConfigService configService;
    private final DataScopeHelper dataScopeHelper;

    /** 分页查询系统配置 */
    @GetMapping
    @RequirePerm("sys:config")
    public Result<PageResult<SysConfig>> page(ConfigQuery query, HttpServletRequest httpRequest) {
        return Result.ok(configService.page(query));
    }

    /** 按配置键读取启用的配置值（登录用户即可，供页面动态读取刷新间隔等参数） */
    @GetMapping("/value/{configKey}")
    public Result<ConfigValueVO> getValue(@PathVariable String configKey, HttpServletRequest httpRequest) {
        dataScopeHelper.requireScope(httpRequest);
        return Result.ok(configService.getEnabledValue(configKey));
    }

    /** 配置项详情 */
    @GetMapping("/{id}")
    @RequirePerm("sys:config")
    public Result<SysConfig> detail(@PathVariable Long id, HttpServletRequest httpRequest) {
        return Result.ok(configService.getConfig(id));
    }

    /** 新增配置项 */
    @PostMapping
    @OperLog(module = "配置管理", type = "新增", description = "新增系统配置")
    @RequirePerm("sys:config:add")
    public Result<Void> create(@Valid @RequestBody ConfigSaveRequest body, HttpServletRequest httpRequest) {
        body.setId(null);
        configService.save(body);
        return Result.ok();
    }

    /** 修改配置项 */
    @PutMapping("/{id}")
    @OperLog(module = "配置管理", type = "修改", description = "修改系统配置")
    @RequirePerm("sys:config:edit")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ConfigSaveRequest body,
                               HttpServletRequest httpRequest) {
        body.setId(id);
        configService.save(body);
        return Result.ok();
    }

    /** 删除配置项（内置配置不可删除） */
    @DeleteMapping("/{id}")
    @OperLog(module = "配置管理", type = "删除", description = "删除系统配置")
    @RequirePerm("sys:config:del")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest httpRequest) {
        configService.delete(id);
        return Result.ok();
    }
}
