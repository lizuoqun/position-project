package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.annotation.RequirePerm;
import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.DeviceQuery;
import com.example.position.dto.DeviceSaveRequest;
import com.example.position.dto.DeviceUserAssignRequest;
import com.example.position.security.DataScopeHelper;
import com.example.position.service.DeviceImportService;
import com.example.position.service.DeviceService;
import com.example.position.service.DeviceTrackService;
import com.example.position.vo.DeviceImportResultVO;
import com.example.position.vo.DeviceMapPointVO;
import com.example.position.vo.DeviceTrackPointVO;
import com.example.position.vo.DeviceUserVO;
import com.example.position.vo.DeviceVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 设备管理接口
 */
@RestController
@RequestMapping("/device")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;
    private final DeviceImportService deviceImportService;
    private final DeviceTrackService deviceTrackService;
    private final DataScopeHelper dataScopeHelper;

    /** 分页查询设备（普通用户仅本人绑定设备） */
    @GetMapping
    @RequirePerm("device:list")
    public Result<PageResult<DeviceVO>> pageDevices(DeviceQuery query, HttpServletRequest request) {
        return Result.ok(deviceService.pageDevices(query, dataScopeHelper.requireScope(request)));
    }

    /** 导出设备列表 Excel（按当前查询条件全量导出，不分页；普通用户仅本人绑定设备） */
    @GetMapping("/export")
    @OperLog(module = "设备管理", type = "导出", description = "导出设备列表")
    @RequirePerm("device:export")
    public void exportDevices(DeviceQuery query, HttpServletRequest request,
                              HttpServletResponse response) throws IOException {
        String fileName = "设备列表_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
        String encodedName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName);
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition");
        deviceService.exportDevices(query, dataScopeHelper.requireScope(request), response.getOutputStream());
    }

    /** 导入设备 Excel（逐行校验入库，返回成功/失败条数及失败原因；所属用户为当前登录用户） */
    @PostMapping("/import")
    @OperLog(module = "设备管理", type = "导入", description = "导入设备")
    @RequirePerm("device:add")
    public Result<DeviceImportResultVO> importDevices(@RequestParam("file") MultipartFile file,
                                                      HttpServletRequest request) {
        return Result.ok(deviceImportService.importDevices(file, dataScopeHelper.requireScope(request)));
    }

    /** 实时监控：全量设备地图点位（含分组/所有者名称，不分页；普通用户仅本人绑定设备） */
    @GetMapping("/map-points")
    @RequirePerm("monitor:view")
    public Result<List<DeviceMapPointVO>> listMapPoints(HttpServletRequest request) {
        return Result.ok(deviceService.listMapPoints(dataScopeHelper.requireScope(request)));
    }

    /** 设备详情 */
    @GetMapping("/{id}")
    @RequirePerm("device:list")
    public Result<DeviceVO> getDevice(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(deviceService.getDevice(id, dataScopeHelper.requireScope(request)));
    }

    /** 新增设备 */
    @PostMapping
    @OperLog(module = "设备管理", type = "新增", description = "新增设备")
    @RequirePerm("device:add")
    public Result<Void> createDevice(@Valid @RequestBody DeviceSaveRequest request,
                                     HttpServletRequest httpRequest) {
        request.setId(null);
        deviceService.saveDevice(request, dataScopeHelper.requireScope(httpRequest));
        return Result.ok();
    }

    /** 修改设备 */
    @PutMapping("/{id}")
    @OperLog(module = "设备管理", type = "修改", description = "修改设备")
    @RequirePerm("device:edit")
    public Result<Void> updateDevice(@PathVariable Long id,
                                     @Valid @RequestBody DeviceSaveRequest request,
                                     HttpServletRequest httpRequest) {
        request.setId(id);
        deviceService.saveDevice(request, dataScopeHelper.requireScope(httpRequest));
        return Result.ok();
    }

    /** 删除设备（逻辑删除） */
    @DeleteMapping("/{id}")
    @OperLog(module = "设备管理", type = "删除", description = "删除设备")
    @RequirePerm("device:del")
    public Result<Void> deleteDevice(@PathVariable Long id, HttpServletRequest request) {
        deviceService.deleteDevice(id, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 修改设备状态（0离线 1在线 2故障 3停用） */
    @PutMapping("/{id}/status")
    @OperLog(module = "设备管理", type = "修改", description = "修改设备状态")
    @RequirePerm("device:edit")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status,
                                     HttpServletRequest request) {
        deviceService.changeStatus(id, status, dataScopeHelper.requireScope(request));
        return Result.ok();
    }

    /** 重置 MQTT 上报令牌 */
    @PutMapping("/{id}/token")
    @OperLog(module = "设备管理", type = "重置", description = "重置设备上报令牌")
    @RequirePerm("device:edit")
    public Result<String> resetToken(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(deviceService.resetToken(id, dataScopeHelper.requireScope(request)));
    }

    /** 设备绑定用户列表（含所有者与被授权查看） */
    @GetMapping("/{id}/users")
    @RequirePerm("device:list")
    public Result<List<DeviceUserVO>> listUsers(@PathVariable Long id, HttpServletRequest request) {
        return Result.ok(deviceService.listDeviceUsers(id, dataScopeHelper.requireScope(request)));
    }

    /** 查询设备历史轨迹（TDengine，按时间升序；普通用户仅本人设备；可按需抽稀与去噪） */
    @GetMapping("/{id}/track")
    @RequirePerm("track:view")
    public Result<List<DeviceTrackPointVO>> getTrack(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "true") boolean denoise,
            @RequestParam(defaultValue = "true") boolean simplify,
            HttpServletRequest request) {
        return Result.ok(deviceTrackService.getTrack(id, startTime, endTime, denoise, simplify,
                dataScopeHelper.requireScope(request)));
    }

    /** 分配被授权查看的用户（全量覆盖） */
    @PutMapping("/{id}/users")
    @OperLog(module = "设备管理", type = "授权", description = "分配设备授权用户")
    @RequirePerm("device:assign")
    public Result<Void> assignUsers(@PathVariable Long id,
                                    @RequestBody DeviceUserAssignRequest request,
                                    HttpServletRequest httpRequest) {
        deviceService.assignDeviceUsers(id, request.getUserIds(), dataScopeHelper.requireScope(httpRequest));
        return Result.ok();
    }
}
