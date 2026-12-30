package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.annotation.RequirePerm;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.AlertRuleQuery;
import com.example.position.dto.AlertRuleSaveRequest;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.AlertRuleService;
import com.example.position.vo.AlertRuleVO;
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
 * 告警规则管理接口
 */
@RestController
@RequestMapping("/alert-rule")
@RequiredArgsConstructor
public class AlertRuleController {

    private final AlertRuleService ruleService;
    private final DataScopeHelper dataScopeHelper;

    /** 分页查询告警规则（普通用户仅本人规则） */
    @GetMapping
    @RequirePerm("alert-rule:list")
    public Result<PageResult<AlertRuleVO>> pageRules(AlertRuleQuery query, HttpServletRequest request) {
        return Result.ok(ruleService.pageRules(query, dataScopeHelper.requireScope(request)));
    }

    /** 告警规则详情 */
    @GetMapping("/{id}")
    @RequirePerm("alert-rule:list")
    public Result<AlertRuleVO> getRule(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(ruleService.getRule(id, dataScopeHelper.requireScope(request)));
    }

    /** 新增告警规则 */
    @PostMapping
    @OperLog(module = "预警管理", type = "新增", description = "新增预警规则")
    @RequirePerm("alert-rule:add")
    public Result<Void> createRule(@Valid @RequestBody AlertRuleSaveRequest body,
                                   HttpServletRequest request) {
        body.setId(null);
        ruleService.saveRule(body, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 修改告警规则 */
    @PutMapping("/{id}")
    @OperLog(module = "预警管理", type = "修改", description = "修改预警规则")
    @RequirePerm("alert-rule:edit")
    public Result<Void> updateRule(@PathVariable Long id,
                                   @Valid @RequestBody AlertRuleSaveRequest body,
                                   HttpServletRequest request) {
        body.setId(id);
        ruleService.saveRule(body, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 删除告警规则 */
    @DeleteMapping("/{id}")
    @OperLog(module = "预警管理", type = "删除", description = "删除预警规则")
    @RequirePerm("alert-rule:del")
    public Result<Void> deleteRule(@PathVariable Long id, HttpServletRequest request) {
        ruleService.deleteRule(id, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 启用 / 停用告警规则 */
    @PutMapping("/{id}/status")
    @OperLog(module = "预警管理", type = "修改", description = "修改预警规则状态")
    @RequirePerm("alert-rule:edit")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status,
                                     HttpServletRequest request) {
        ruleService.changeStatus(id, status, dataScopeHelper.requireScope(request));
        return Result.ok();
    }
}
