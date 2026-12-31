package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.DeviceQuery;
import com.example.position.dto.DeviceSaveRequest;
import com.example.position.entity.Device;
import com.example.position.entity.DeviceGroup;
import com.example.position.entity.SysUser;
import com.example.position.entity.UserDevice;
import com.example.position.mapper.DeviceGroupMapper;
import com.example.position.mapper.DeviceMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.mapper.UserDeviceMapper;
import com.example.position.security.DataScope;
import com.example.position.vo.DeviceMapPointVO;
import com.example.position.vo.DeviceUserVO;
import com.example.position.vo.DeviceVO;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 设备管理服务：设备 CRUD、状态维护、令牌重置、授权用户绑定
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final DeviceGroupMapper groupMapper;
    private final UserDeviceMapper userDeviceMapper;
    private final SysUserMapper userMapper;

    /** 分页查询设备（普通用户仅查询已绑定到本人的设备） */
    public PageResult<DeviceVO> pageDevices(DeviceQuery query, DataScope scope) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        Page<Device> page = deviceMapper.selectPage(new Page<>(pageNum, pageSize), buildQueryWrapper(query, scope));
        List<Device> records = page.getRecords();
        Map<Long, String> groupNames = loadGroupNames(records.stream()
                .map(Device::getGroupId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, String> userNames = loadUserNames(records.stream()
                .map(Device::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet()));

        return new PageResult<>(
                records.stream().map(d -> toVO(d, groupNames, userNames)).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /** 按查询条件查询全部设备（不分页，供导出使用；普通用户仅本人绑定设备） */
    public List<DeviceVO> listDevices(DeviceQuery query, DataScope scope) {
        List<Device> devices = deviceMapper.selectList(buildQueryWrapper(query, scope));
        Map<Long, String> groupNames = loadGroupNames(devices.stream()
                .map(Device::getGroupId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, String> userNames = loadUserNames(devices.stream()
                .map(Device::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet()));
        return devices.stream().map(d -> toVO(d, groupNames, userNames)).toList();
    }

    /** 按查询条件导出设备列表为 Excel(.xlsx) */
    public void exportDevices(DeviceQuery query, DataScope scope, OutputStream outputStream) throws IOException {
        List<DeviceVO> devices = listDevices(query, scope);
        String[] headers = {
                "序号", "设备编号", "设备名称", "设备型号", "固件版本", "IMEI", "SIM卡号",
                "所属分组", "所属用户", "状态", "经度", "纬度", "最后上报时间", "创建时间"
        };
        int[] widths = {8, 16, 20, 14, 14, 20, 18, 16, 16, 10, 14, 14, 22, 22};

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("设备列表");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle centerStyle = createCenterStyle(workbook);

            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(24);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, widths[i] * 256);
            }

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (int i = 0; i < devices.size(); i++) {
                DeviceVO d = devices.get(i);
                Row row = sheet.createRow(i + 1);
                row.setHeightInPoints(20);
                int col = 0;
                setCell(row, col++, i + 1, centerStyle);
                setCell(row, col++, d.getDeviceNo(), dataStyle);
                setCell(row, col++, d.getDeviceName(), dataStyle);
                setCell(row, col++, d.getModel(), dataStyle);
                setCell(row, col++, d.getFirmwareVersion(), dataStyle);
                setCell(row, col++, d.getImei(), dataStyle);
                setCell(row, col++, d.getSimNo(), dataStyle);
                setCell(row, col++, d.getGroupName(), dataStyle);
                setCell(row, col++, d.getOwnerName(), dataStyle);
                setCell(row, col++, statusLabel(d.getStatus()), centerStyle);
                setCell(row, col++, formatDecimal(d.getLastLng()), centerStyle);
                setCell(row, col++, formatDecimal(d.getLastLat()), centerStyle);
                setCell(row, col++, formatTime(d.getLastReportTime(), formatter), centerStyle);
                setCell(row, col, formatTime(d.getCreatedAt(), formatter), centerStyle);
            }

            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, Math.max(devices.size(), 1), 0, headers.length - 1));
            workbook.write(outputStream);
            outputStream.flush();
        }
    }

    private LambdaQueryWrapper<Device> buildQueryWrapper(DeviceQuery query, DataScope scope) {
        String keyword = query == null ? null : trimToNull(query.getKeyword());
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null) {
            wrapper.and(w -> w.like(Device::getDeviceNo, keyword)
                    .or().like(Device::getDeviceName, keyword)
                    .or().like(Device::getImei, keyword)
                    .or().like(Device::getSimNo, keyword));
        }
        if (query != null) {
            wrapper.eq(query.getStatus() != null, Device::getStatus, query.getStatus())
                    .eq(query.getGroupId() != null, Device::getGroupId, query.getGroupId())
                    .eq(query.getOwnerId() != null, Device::getOwnerId, query.getOwnerId());
        }
        if (scope != null && !scope.admin()) {
            wrapper.inSql(Device::getId, accessibleDeviceIdsSql(scope.userId()));
        }
        return wrapper.orderByDesc(Device::getId);
    }

    private CellStyle createHeaderStyle(XSSFWorkbook workbook) {
        XSSFCellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 0x40, (byte) 0x9E, (byte) 0xFF}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        return style;
    }

    private CellStyle createDataStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle createCenterStyle(XSSFWorkbook workbook) {
        CellStyle style = createDataStyle(workbook);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private void setCell(Row row, int col, Object value, CellStyle style) {
        Cell cell = row.createCell(col);
        if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else {
            cell.setCellValue(value == null ? "" : value.toString());
        }
        cell.setCellStyle(style);
    }

    private String statusLabel(Integer status) {
        if (status == null) return "-";
        return switch (status) {
            case 0 -> "离线";
            case 1 -> "在线";
            case 2 -> "故障";
            case 3 -> "停用";
            default -> "未知";
        };
    }

    private String formatDecimal(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    private String formatTime(LocalDateTime time, DateTimeFormatter formatter) {
        return time == null ? "" : time.format(formatter);
    }

    /** 实时监控：全量设备地图点位（普通用户仅返回本人绑定设备） */
    public List<DeviceMapPointVO> listMapPoints(DataScope scope) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<Device>().orderByAsc(Device::getId);
        if (scope != null && !scope.admin()) {
            wrapper.inSql(Device::getId, accessibleDeviceIdsSql(scope.userId()));
        }
        List<Device> devices = deviceMapper.selectList(wrapper);
        Map<Long, String> groupNames = loadGroupNames(devices.stream()
                .map(Device::getGroupId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, String> userNames = loadUserNames(devices.stream()
                .map(Device::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet()));

        return devices.stream().map(d -> {
            DeviceMapPointVO vo = new DeviceMapPointVO();
            vo.setId(d.getId());
            vo.setDeviceNo(d.getDeviceNo());
            vo.setDeviceName(d.getDeviceName());
            vo.setStatus(d.getStatus());
            vo.setLastLng(d.getLastLng());
            vo.setLastLat(d.getLastLat());
            vo.setLastReportTime(d.getLastReportTime());
            vo.setGroupId(d.getGroupId());
            vo.setGroupName(groupNames.get(d.getGroupId()));
            vo.setOwnerId(d.getOwnerId());
            vo.setOwnerName(userNames.get(d.getOwnerId()));
            vo.setHasLocation(d.getLastLng() != null && d.getLastLat() != null);
            return vo;
        }).toList();
    }

    /** 设备详情 */
    public DeviceVO getDevice(Long id, DataScope scope) {
        Device device = requireAccessibleDevice(id, scope);
        Set<Long> groupIds = device.getGroupId() == null ? Set.of() : Set.of(device.getGroupId());
        Set<Long> ownerIds = device.getOwnerId() == null ? Set.of() : Set.of(device.getOwnerId());
        return toVO(device, loadGroupNames(groupIds), loadUserNames(ownerIds));
    }

    /** 新增或修改设备（普通用户仅能维护自己拥有的设备，所有者强制为本人） */
    @Transactional(rollbackFor = Exception.class)
    public void saveDevice(DeviceSaveRequest req, DataScope scope) {
        String deviceNo = req.getDeviceNo().trim();
        long excludeId = req.getId() == null ? 0L : req.getId();
        if (deviceMapper.countDeviceNoIncludeDeleted(deviceNo, excludeId) > 0) {
            throw new BusinessException("设备编号已存在（含已删除设备）：" + deviceNo);
        }

        String imei = trimToNull(req.getImei());
        if (imei != null) {
            Long duplicated = deviceMapper.selectCount(new LambdaQueryWrapper<Device>()
                    .eq(Device::getImei, imei)
                    .ne(req.getId() != null, Device::getId, req.getId()));
            if (duplicated != null && duplicated > 0) {
                throw new BusinessException("IMEI 已被其他设备占用：" + imei);
            }
        }

        Integer status = req.getStatus();
        if (status != null && (status < 0 || status > 3)) {
            throw new BusinessException("设备状态只能为 0(离线)、1(在线)、2(故障)、3(停用)");
        }
        Long ownerId = scope != null && !scope.admin() ? scope.userId() : req.getOwnerId();
        if (ownerId != null) {
            requireUser(ownerId);
        }
        if (req.getGroupId() != null) {
            requireGroup(req.getGroupId());
        }

        String token = trimToNull(req.getMqttToken());

        if (req.getId() == null) {
            Device entity = new Device();
            entity.setDeviceNo(deviceNo);
            entity.setDeviceName(trimToNull(req.getDeviceName()));
            entity.setImei(imei);
            entity.setModel(trimToNull(req.getModel()));
            entity.setSimNo(trimToNull(req.getSimNo()));
            entity.setFirmwareVersion(trimToNull(req.getFirmwareVersion()));
            entity.setMqttToken(token != null ? token : generateToken());
            entity.setOwnerId(ownerId);
            entity.setGroupId(req.getGroupId());
            entity.setStatus(status == null ? 0 : status);
            deviceMapper.insert(entity);
            syncOwnerBinding(entity.getId(), entity.getOwnerId());
            return;
        }

        Device existing = requireOwnedDevice(req.getId(), scope);
        LambdaUpdateWrapper<Device> update = new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, req.getId())
                .set(Device::getDeviceNo, deviceNo)
                .set(Device::getDeviceName, trimToNull(req.getDeviceName()))
                .set(Device::getImei, imei)
                .set(Device::getModel, trimToNull(req.getModel()))
                .set(Device::getSimNo, trimToNull(req.getSimNo()))
                .set(Device::getFirmwareVersion, trimToNull(req.getFirmwareVersion()))
                .set(Device::getOwnerId, ownerId == null && !scope.admin() ? existing.getOwnerId() : ownerId)
                .set(Device::getGroupId, req.getGroupId())
                .set(Device::getStatus, status == null ? existing.getStatus() : status);
        // 令牌留空表示不修改
        if (token != null) {
            update.set(Device::getMqttToken, token);
        }
        deviceMapper.update(null, update);
        syncOwnerBinding(req.getId(), ownerId == null && !scope.admin() ? existing.getOwnerId() : ownerId);
    }

    /** 删除设备（逻辑删除），并清理用户绑定关系 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteDevice(Long id, DataScope scope) {
        requireOwnedDevice(id, scope);
        deviceMapper.deleteById(id);
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, id));
    }

    /** 修改设备状态 */
    public void changeStatus(Long id, Integer status, DataScope scope) {
        if (status == null || status < 0 || status > 3) {
            throw new BusinessException("设备状态只能为 0(离线)、1(在线)、2(故障)、3(停用)");
        }
        requireOwnedDevice(id, scope);
        deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, id)
                .set(Device::getStatus, status));
    }

    /** 重置 MQTT 上报令牌，返回新令牌明文（仅本次返回） */
    public String resetToken(Long id, DataScope scope) {
        requireOwnedDevice(id, scope);
        String token = generateToken();
        deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, id)
                .set(Device::getMqttToken, token));
        return token;
    }

    /** 查询设备绑定用户（含所有者与被授权查看） */
    public List<DeviceUserVO> listDeviceUsers(Long id, DataScope scope) {
        requireAccessibleDevice(id, scope);
        List<UserDevice> bindings = userDeviceMapper.selectList(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, id)
                .orderByAsc(UserDevice::getRelationType)
                .orderByAsc(UserDevice::getUserId));
        if (bindings.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = bindings.stream().map(UserDevice::getUserId).distinct().toList();
        Map<Long, SysUser> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));

        List<DeviceUserVO> result = new ArrayList<>();
        for (UserDevice binding : bindings) {
            SysUser user = userMap.get(binding.getUserId());
            if (user == null) {
                continue;
            }
            DeviceUserVO vo = new DeviceUserVO();
            vo.setUserId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setRelationType(binding.getRelationType());
            result.add(vo);
        }
        return result;
    }

    /** 全量覆盖设备的“被授权查看”用户（所有者关系保持不变） */
    @Transactional(rollbackFor = Exception.class)
    public void assignDeviceUsers(Long id, List<Long> userIds, DataScope scope) {
        Device device = requireOwnedDevice(id, scope);
        List<Long> distinctIds = userIds == null ? List.of()
                : userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (!distinctIds.isEmpty()) {
            List<SysUser> users = userMapper.selectBatchIds(distinctIds);
            if (users.size() != distinctIds.size()) {
                throw new BusinessException("存在无效的用户ID");
            }
        }
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, id)
                .eq(UserDevice::getRelationType, 2));
        for (Long userId : distinctIds) {
            // 所有者已由 relation_type=1 绑定，跳过避免唯一键冲突
            if (userId.equals(device.getOwnerId())) {
                continue;
            }
            userDeviceMapper.bind(userId, id, 2);
        }
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private Device requireDevice(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(404, "设备不存在");
        }
        return device;
    }

    /** 查询可访问设备：管理员任意设备；普通用户须为所有者或被授权查看 */
    private Device requireAccessibleDevice(Long id, DataScope scope) {
        Device device = requireDevice(id);
        if (scope != null && !scope.admin()
                && !scope.userId().equals(device.getOwnerId())
                && userDeviceMapper.selectCount(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, id)
                .eq(UserDevice::getUserId, scope.userId())) == 0) {
            throw new BusinessException(403, "无权访问该设备");
        }
        return device;
    }

    /**
     * 批量校验设备可访问性并返回设备映射：管理员可访问任意设备，
     * 普通用户须为设备所有者或被授权查看；存在不可访问设备时抛出 403
     */
    public Map<Long, Device> mapAccessibleDevices(Collection<Long> deviceIds, DataScope scope) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = deviceIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Device> devices = deviceMapper.selectBatchIds(ids);
        Map<Long, Device> deviceMap = devices.stream()
                .collect(Collectors.toMap(Device::getId, d -> d, (a, b) -> a));
        if (deviceMap.size() != ids.size()) {
            throw new BusinessException("部分设备不存在或已删除");
        }
        if (scope != null && !scope.admin()) {
            Set<Long> granted = userDeviceMapper.selectList(new LambdaQueryWrapper<UserDevice>()
                            .in(UserDevice::getDeviceId, ids)
                            .eq(UserDevice::getUserId, scope.userId()))
                    .stream().map(UserDevice::getDeviceId).collect(Collectors.toSet());
            for (Device device : devices) {
                if (!scope.userId().equals(device.getOwnerId()) && !granted.contains(device.getId())) {
                    throw new BusinessException(403, "无权访问设备：" + device.getDeviceNo());
                }
            }
        }
        return deviceMap;
    }

    /** 校验设备写权限：管理员任意设备；普通用户仅限自己拥有的设备 */
    public Device requireOwnedDevice(Long id, DataScope scope) {
        Device device = requireDevice(id);
        if (scope != null && !scope.admin() && !scope.userId().equals(device.getOwnerId())) {
            throw new BusinessException(403, "无权操作该设备");
        }
        return device;
    }

    private String accessibleDeviceIdsSql(Long userId) {
        return "SELECT device_id FROM user_device WHERE user_id = " + userId + " AND deleted = 0";
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("所属用户不存在");
        }
        return user;
    }

    private DeviceGroup requireGroup(Long id) {
        DeviceGroup group = groupMapper.selectById(id);
        if (group == null) {
            throw new BusinessException("所属分组不存在");
        }
        return group;
    }

    /** 同步所有者绑定关系：先清 relation_type=1，再按 ownerId 重建 */
    private void syncOwnerBinding(Long deviceId, Long ownerId) {
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, deviceId)
                .eq(UserDevice::getRelationType, 1));
        if (ownerId == null) {
            return;
        }
        // 新所有者若此前是“被授权查看”关系，先逻辑删除，bind 会复用原记录恢复为所有者关系
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, deviceId)
                .eq(UserDevice::getUserId, ownerId));
        userDeviceMapper.bind(ownerId, deviceId, 1);
    }

    private Map<Long, String> loadGroupNames(Set<Long> groupIds) {
        if (groupIds.isEmpty()) {
            return Map.of();
        }
        return groupMapper.selectBatchIds(groupIds).stream()
                .collect(Collectors.toMap(DeviceGroup::getId, DeviceGroup::getGroupName));
    }

    private Map<Long, String> loadUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, DeviceService::displayName));
    }

    private DeviceVO toVO(Device device, Map<Long, String> groupNames, Map<Long, String> userNames) {
        DeviceVO vo = new DeviceVO();
        vo.setId(device.getId());
        vo.setDeviceNo(device.getDeviceNo());
        vo.setDeviceName(device.getDeviceName());
        vo.setImei(device.getImei());
        vo.setModel(device.getModel());
        vo.setSimNo(device.getSimNo());
        vo.setFirmwareVersion(device.getFirmwareVersion());
        vo.setOwnerId(device.getOwnerId());
        vo.setOwnerName(device.getOwnerId() == null ? null : userNames.get(device.getOwnerId()));
        vo.setGroupId(device.getGroupId());
        vo.setGroupName(device.getGroupId() == null ? null : groupNames.get(device.getGroupId()));
        vo.setStatus(device.getStatus());
        vo.setLastLng(device.getLastLng());
        vo.setLastLat(device.getLastLat());
        vo.setLastReportTime(device.getLastReportTime());
        vo.setTokenConfigured(StringUtils.hasText(device.getMqttToken()));
        vo.setCreatedAt(device.getCreatedAt());
        vo.setUpdatedAt(device.getUpdatedAt());
        return vo;
    }

    private static String displayName(SysUser user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
