package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.GeofenceQuery;
import com.example.position.dto.GeofenceSaveRequest;
import com.example.position.service.GeofenceService;
import com.example.position.vo.GeofenceVO;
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
 * 围栏管理接口
 */
@RestController
@RequestMapping("/geofence")
@RequiredArgsConstructor
public class GeofenceController {

    private final GeofenceService geofenceService;

    /** 分页查询围栏 */
    @GetMapping
    public Result<PageResult<GeofenceVO>> pageGeofences(GeofenceQuery query) {
        return Result.ok(geofenceService.pageGeofences(query));
    }

    /** 围栏详情 */
    @GetMapping("/{id}")
    public Result<GeofenceVO> getGeofence(@PathVariable Long id) {
        return Result.ok(geofenceService.getGeofence(id));
    }

    /** 新增围栏 */
    @PostMapping
    public Result<Void> createGeofence(@Valid @RequestBody GeofenceSaveRequest request) {
        request.setId(null);
        geofenceService.saveGeofence(request);
        return Result.ok();
    }

    /** 修改围栏 */
    @PutMapping("/{id}")
    public Result<Void> updateGeofence(@PathVariable Long id,
                                       @Valid @RequestBody GeofenceSaveRequest request) {
        request.setId(id);
        geofenceService.saveGeofence(request);
        return Result.ok();
    }

    /** 删除围栏 */
    @DeleteMapping("/{id}")
    public Result<Void> deleteGeofence(@PathVariable Long id) {
        geofenceService.deleteGeofence(id);
        return Result.ok();
    }

    /** 启用 / 停用围栏 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        geofenceService.changeStatus(id, status);
        return Result.ok();
    }
}
