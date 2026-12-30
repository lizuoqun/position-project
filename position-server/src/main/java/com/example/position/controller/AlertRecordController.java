package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.annotation.RequirePerm;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.AlertHandleRequest;
import com.example.position.dto.AlertRecordQuery;
import com.example.position.entity.SysUser;
import com.example.position.security.CurrentUserResolver;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.AlertRecordService;
import com.example.position.vo.AlertRecordVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 告警记录管理接口
 */
@RestController
@RequestMapping("/alert-record")
@RequiredArgsConstructor
public class AlertRecordController {

    private final AlertRecordService recordService;
    private final CurrentUserResolver currentUserResolver;
    private final DataScopeHelper dataScopeHelper;

    /** 分页查询告警记录（普通用户仅本人告警） */
    @GetMapping
    @RequirePerm("alert:list")
    public Result<PageResult<AlertRecordVO>> pageRecords(AlertRecordQuery query, HttpServletRequest request) {
        return Result.ok(recordService.pageRecords(query, dataScopeHelper.requireScope(request)));
    }

    /** 告警记录详情 */
    @GetMapping("/{id}")
    @RequirePerm("alert:list")
    public Result<AlertRecordVO> getRecord(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(recordService.getRecord(id, dataScopeHelper.requireScope(request)));
    }

    /** 批量处理 / 忽略告警（记录当前处理人） */
    @PostMapping("/handle")
    @OperLog(module = "预警管理", type = "处理", description = "处理告警记录")
    @RequirePerm("alert:handle")
    public Result<Integer> handleRecords(HttpServletRequest request,
                                         @Valid @RequestBody AlertHandleRequest body) {
        SysUser current = currentUserResolver.requireCurrentUser(request);
        return Result.ok(recordService.handleRecords(body, current.getId(), dataScopeHelper.requireScope(request)));
    }

    /** 删除告警记录 */
    @DeleteMapping("/{id}")
    @OperLog(module = "预警管理", type = "删除", description = "删除告警记录")
    @RequirePerm("alert:del")
    public Result<Void> deleteRecord(@PathVariable Long id, HttpServletRequest request) {
        recordService.deleteRecord(id, dataScopeHelper.requireScope(request));
        return Result.ok();
    }
}
