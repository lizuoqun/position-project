package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.annotation.RequirePerm;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.GeofenceQuery;
import com.example.position.dto.GeofenceSaveRequest;
import com.example.position.security.CurrentUserResolver;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.GeofenceService;
import com.example.position.vo.GeofenceVO;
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

import java.util.List;

/**
 * 围栏管理接口
 */
@RestController
@RequestMapping("/geofence")
@RequiredArgsConstructor
public class GeofenceController {

    private final GeofenceService geofenceService;
    private final CurrentUserResolver currentUserResolver;
    private final DataScopeHelper dataScopeHelper;

    /** 当前登录用户的全部围栏（不分页，供实时监控地图展示） */
    @GetMapping("/my")
    @RequirePerm({"monitor:view", "geofence:list"})
    public Result<List<GeofenceVO>> listMyGeofences(HttpServletRequest request) {
        Long userId = currentUserResolver.requireCurrentUser(request).getId();
        return Result.ok(geofenceService.listByUser(userId));
    }

    /** 分页查询围栏（普通用户仅本人围栏） */
    @GetMapping
    @RequirePerm("geofence:list")
    public Result<PageResult<GeofenceVO>> pageGeofences(GeofenceQuery query, HttpServletRequest request) {
        return Result.ok(geofenceService.pageGeofences(query, dataScopeHelper.requireScope(request)));
    }

    /** 围栏详情 */
    @GetMapping("/{id}")
    @RequirePerm("geofence:list")
    public Result<GeofenceVO> getGeofence(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(geofenceService.getGeofence(id, dataScopeHelper.requireScope(request)));
    }

    /** 新增围栏 */
    @PostMapping
    @OperLog(module = "围栏管理", type = "新增", description = "新增围栏")
    @RequirePerm("geofence:add")
    public Result<Void> createGeofence(@Valid @RequestBody GeofenceSaveRequest body,
                                       HttpServletRequest request) {
        body.setId(null);
        geofenceService.saveGeofence(body, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 修改围栏 */
    @PutMapping("/{id}")
    @OperLog(module = "围栏管理", type = "修改", description = "修改围栏")
    @RequirePerm("geofence:edit")
    public Result<Void> updateGeofence(@PathVariable Long id,
                                       @Valid @RequestBody GeofenceSaveRequest body,
                                       HttpServletRequest request) {
        body.setId(id);
        geofenceService.saveGeofence(body, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 删除围栏 */
    @DeleteMapping("/{id}")
    @OperLog(module = "围栏管理", type = "删除", description = "删除围栏")
    @RequirePerm("geofence:del")
    public Result<Void> deleteGeofence(@PathVariable Long id, HttpServletRequest request) {
        geofenceService.deleteGeofence(id, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 启用 / 停用围栏 */
    @PutMapping("/{id}/status")
    @OperLog(module = "围栏管理", type = "修改", description = "修改围栏状态")
    @RequirePerm("geofence:edit")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status,
                                     HttpServletRequest request) {
        geofenceService.changeStatus(id, status, dataScopeHelper.requireScope(request));
        return Result.ok();
    }
}
