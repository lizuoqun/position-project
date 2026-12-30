package com.example.position.controller;

import com.example.position.annotation.RequirePerm;
import com.example.position.common.Result;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.HomeService;
import com.example.position.vo.HomeStatsVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页接口
 */
@RestController
@RequestMapping("/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;
    private final DataScopeHelper dataScopeHelper;

    /** 首页统计概览（设备总数、在线设备、今日上报、待处理告警；普通用户仅统计本人可见数据） */
    @GetMapping("/stats")
    @RequirePerm("home:view")
    public Result<HomeStatsVO> stats(HttpServletRequest request) {
        return Result.ok(homeService.getStats(dataScopeHelper.requireScope(request)));
    }
}
