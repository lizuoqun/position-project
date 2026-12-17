package com.example.position.controller;

import com.example.position.common.Result;
import com.example.position.dto.DeviceGroupSaveRequest;
import com.example.position.service.DeviceGroupService;
import com.example.position.vo.DeviceGroupVO;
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

import java.util.List;

/**
 * 设备分组管理接口
 */
@RestController
@RequestMapping("/device-group")
@RequiredArgsConstructor
public class DeviceGroupController {

    private final DeviceGroupService deviceGroupService;

    /** 全部分组（扁平列表，前端组树） */
    @GetMapping
    public Result<List<DeviceGroupVO>> listAll() {
        return Result.ok(deviceGroupService.listAll());
    }

    /** 新增分组 */
    @PostMapping
    public Result<Void> createGroup(@Valid @RequestBody DeviceGroupSaveRequest request) {
        request.setId(null);
        deviceGroupService.saveGroup(request);
        return Result.ok();
    }

    /** 修改分组 */
    @PutMapping("/{id}")
    public Result<Void> updateGroup(@PathVariable Long id, @Valid @RequestBody DeviceGroupSaveRequest request) {
        request.setId(id);
        deviceGroupService.saveGroup(request);
        return Result.ok();
    }

    /** 删除分组 */
    @DeleteMapping("/{id}")
    public Result<Void> deleteGroup(@PathVariable Long id) {
        deviceGroupService.deleteGroup(id);
        return Result.ok();
    }
}
