package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.AlertRuleQuery;
import com.example.position.dto.AlertRuleSaveRequest;
import com.example.position.service.AlertRuleService;
import com.example.position.vo.AlertRuleVO;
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

    /** 分页查询告警规则 */
    @GetMapping
    public Result<PageResult<AlertRuleVO>> pageRules(AlertRuleQuery query) {
        return Result.ok(ruleService.pageRules(query));
    }

    /** 告警规则详情 */
    @GetMapping("/{id}")
    public Result<AlertRuleVO> getRule(@PathVariable Long id) {
        return Result.ok(ruleService.getRule(id));
    }

    /** 新增告警规则 */
    @PostMapping
    public Result<Void> createRule(@Valid @RequestBody AlertRuleSaveRequest request) {
        request.setId(null);
        ruleService.saveRule(request);
        return Result.ok();
    }

    /** 修改告警规则 */
    @PutMapping("/{id}")
    public Result<Void> updateRule(@PathVariable Long id,
                                   @Valid @RequestBody AlertRuleSaveRequest request) {
        request.setId(id);
        ruleService.saveRule(request);
        return Result.ok();
    }

    /** 删除告警规则 */
    @DeleteMapping("/{id}")
    public Result<Void> deleteRule(@PathVariable Long id) {
        ruleService.deleteRule(id);
        return Result.ok();
    }

    /** 启用 / 停用告警规则 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        ruleService.changeStatus(id, status);
        return Result.ok();
    }
}
