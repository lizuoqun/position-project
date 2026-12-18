package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.DeviceQuery;
import com.example.position.dto.DeviceSaveRequest;
import com.example.position.dto.DeviceUserAssignRequest;
import com.example.position.service.DeviceService;
import com.example.position.vo.DeviceMapPointVO;
import com.example.position.vo.DeviceUserVO;
import com.example.position.vo.DeviceVO;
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
 * 设备管理接口
 */
@RestController
@RequestMapping("/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    /** 分页查询设备 */
    @GetMapping
    public Result<PageResult<DeviceVO>> pageDevices(DeviceQuery query) {
        return Result.ok(deviceService.pageDevices(query));
    }

    /** 实时监控：全量设备地图点位（含分组/所有者名称，不分页） */
    @GetMapping("/map-points")
    public Result<List<DeviceMapPointVO>> listMapPoints() {
        return Result.ok(deviceService.listMapPoints());
    }

    /** 设备详情 */
    @GetMapping("/{id}")
    public Result<DeviceVO> getDevice(@PathVariable Long id) {
        return Result.ok(deviceService.getDevice(id));
    }

    /** 新增设备 */
    @PostMapping
    public Result<Void> createDevice(@Valid @RequestBody DeviceSaveRequest request) {
        request.setId(null);
        deviceService.saveDevice(request);
        return Result.ok();
    }

    /** 修改设备 */
    @PutMapping("/{id}")
    public Result<Void> updateDevice(@PathVariable Long id, @Valid @RequestBody DeviceSaveRequest request) {
        request.setId(id);
        deviceService.saveDevice(request);
        return Result.ok();
    }

    /** 删除设备（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> deleteDevice(@PathVariable Long id) {
        deviceService.deleteDevice(id);
        return Result.ok();
    }

    /** 修改设备状态（0离线 1在线 2故障 3停用） */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        deviceService.changeStatus(id, status);
        return Result.ok();
    }

    /** 重置 MQTT 上报令牌 */
    @PutMapping("/{id}/token")
    public Result<String> resetToken(@PathVariable Long id) {
        return Result.ok(deviceService.resetToken(id));
    }

    /** 设备绑定用户列表（含所有者与被授权查看） */
    @GetMapping("/{id}/users")
    public Result<List<DeviceUserVO>> listUsers(@PathVariable Long id) {
        return Result.ok(deviceService.listDeviceUsers(id));
    }

    /** 分配被授权查看的用户（全量覆盖） */
    @PutMapping("/{id}/users")
    public Result<Void> assignUsers(@PathVariable Long id, @RequestBody DeviceUserAssignRequest request) {
        deviceService.assignDeviceUsers(id, request.getUserIds());
        return Result.ok();
    }
}
