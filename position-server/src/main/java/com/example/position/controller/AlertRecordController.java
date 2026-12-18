package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.AlertHandleRequest;
import com.example.position.dto.AlertRecordQuery;
import com.example.position.entity.SysUser;
import com.example.position.security.CurrentUserResolver;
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

    /** 分页查询告警记录 */
    @GetMapping
    public Result<PageResult<AlertRecordVO>> pageRecords(AlertRecordQuery query) {
        return Result.ok(recordService.pageRecords(query));
    }

    /** 告警记录详情 */
    @GetMapping("/{id}")
    public Result<AlertRecordVO> getRecord(@PathVariable Long id) {
        return Result.ok(recordService.getRecord(id));
    }

    /** 批量处理 / 忽略告警（记录当前处理人） */
    @PostMapping("/handle")
    public Result<Integer> handleRecords(HttpServletRequest request,
                                         @Valid @RequestBody AlertHandleRequest body) {
        SysUser current = currentUserResolver.requireCurrentUser(request);
        return Result.ok(recordService.handleRecords(body, current.getId()));
    }

    /** 删除告警记录 */
    @DeleteMapping("/{id}")
    public Result<Void> deleteRecord(@PathVariable Long id) {
        recordService.deleteRecord(id);
        return Result.ok();
    }
}
