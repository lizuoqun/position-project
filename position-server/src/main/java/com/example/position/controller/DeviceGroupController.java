package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.annotation.RequirePerm;
import com.example.position.common.Result;
import com.example.position.dto.DeviceGroupSaveRequest;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.DeviceGroupService;
import com.example.position.vo.DeviceGroupVO;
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

import java.util.List;

/**
 * 设备分组管理接口
 */
@RestController
@RequestMapping("/device-group")
@RequiredArgsConstructor
public class DeviceGroupController {

    private final DeviceGroupService deviceGroupService;
    private final DataScopeHelper dataScopeHelper;

    /** 可见分组（扁平列表，前端组树；普通用户仅本人相关分组） */
    @GetMapping
    @RequirePerm("device-group:list")
    public Result<List<DeviceGroupVO>> listAll(HttpServletRequest request) {
        return Result.ok(deviceGroupService.listAll(dataScopeHelper.requireScope(request)));
    }

    /** 新增分组 */
    @PostMapping
    @OperLog(module = "设备分组", type = "新增", description = "新增设备分组")
    @RequirePerm("device-group:add")
    public Result<Void> createGroup(@Valid @RequestBody DeviceGroupSaveRequest request,
                                    HttpServletRequest httpRequest) {
        request.setId(null);
        deviceGroupService.saveGroup(request, dataScopeHelper.requireScope(httpRequest));
        return Result.ok();
    }

    /** 修改分组 */
    @PutMapping("/{id}")
    @OperLog(module = "设备分组", type = "修改", description = "修改设备分组")
    @RequirePerm("device-group:edit")
    public Result<Void> updateGroup(@PathVariable Long id, @Valid @RequestBody DeviceGroupSaveRequest request,
                                    HttpServletRequest httpRequest) {
        request.setId(id);
        deviceGroupService.saveGroup(request, dataScopeHelper.requireScope(httpRequest));
        return Result.ok();
    }

    /** 删除分组 */
    @DeleteMapping("/{id}")
    @OperLog(module = "设备分组", type = "删除", description = "删除设备分组")
    @RequirePerm("device-group:del")
    public Result<Void> deleteGroup(@PathVariable Long id, HttpServletRequest request) {
        deviceGroupService.deleteGroup(id, dataScopeHelper.requireScope(request));
        return Result.ok();
    }
}
