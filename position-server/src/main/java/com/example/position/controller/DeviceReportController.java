package com.example.position.controller;

import com.example.position.annotation.RequirePerm;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.DeviceReportQuery;
import com.example.position.dto.DeviceReportRequest;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.DeviceReportService;
import com.example.position.vo.DeviceReportPointVO;
import com.example.position.vo.DeviceReportVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备位置模拟上报接口
 */
@RestController
@RequestMapping("/device-report")
@RequiredArgsConstructor
public class DeviceReportController {

    private final DeviceReportService reportService;
    private final DataScopeHelper dataScopeHelper;

    /** 提交一次设备位置上报（写入上报记录并刷新设备最新位置） */
    @PostMapping
    @RequirePerm("report:submit")
    public Result<Void> submitReport(@Valid @RequestBody DeviceReportRequest request,
                                     HttpServletRequest httpRequest) {
        reportService.submitReport(request, dataScopeHelper.requireScope(httpRequest));
        return Result.ok();
    }

    /** 分页查询上报记录（管理员全部，普通用户仅本人绑定设备） */
    @GetMapping
    @RequirePerm("report:view")
    public Result<PageResult<DeviceReportVO>> pageReports(DeviceReportQuery query,
                                                          HttpServletRequest httpRequest) {
        return Result.ok(reportService.pageReports(query, dataScopeHelper.requireScope(httpRequest)));
    }

    /** 分页查询上报点位（TDengine 轨迹库，包含 MQTT 与手动模拟上报的全部点位） */
    @GetMapping("/points")
    @RequirePerm("report:view")
    public Result<PageResult<DeviceReportPointVO>> pagePoints(DeviceReportQuery query,
                                                              HttpServletRequest httpRequest) {
        return Result.ok(reportService.pageReportPoints(query,
                dataScopeHelper.requireScope(httpRequest)));
    }
}
