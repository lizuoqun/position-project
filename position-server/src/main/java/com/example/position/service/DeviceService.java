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
import com.example.position.vo.DeviceMapPointVO;
import com.example.position.vo.DeviceUserVO;
import com.example.position.vo.DeviceVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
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

    /** 分页查询设备 */
    public PageResult<DeviceVO> pageDevices(DeviceQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        String keyword = trimToNull(query.getKeyword());
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null) {
            wrapper.and(w -> w.like(Device::getDeviceNo, keyword)
                    .or().like(Device::getDeviceName, keyword)
                    .or().like(Device::getImei, keyword)
                    .or().like(Device::getSimNo, keyword));
        }
        wrapper.eq(query.getStatus() != null, Device::getStatus, query.getStatus())
                .eq(query.getGroupId() != null, Device::getGroupId, query.getGroupId())
                .eq(query.getOwnerId() != null, Device::getOwnerId, query.getOwnerId())
                .orderByDesc(Device::getId);

        Page<Device> page = deviceMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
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

    /** 实时监控：全量设备地图点位（不分页，仅返回展示所需字段） */
    public List<DeviceMapPointVO> listMapPoints() {
        List<Device> devices = deviceMapper.selectList(
                new LambdaQueryWrapper<Device>().orderByAsc(Device::getId));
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
    public DeviceVO getDevice(Long id) {
        Device device = requireDevice(id);
        Set<Long> groupIds = device.getGroupId() == null ? Set.of() : Set.of(device.getGroupId());
        Set<Long> ownerIds = device.getOwnerId() == null ? Set.of() : Set.of(device.getOwnerId());
        return toVO(device, loadGroupNames(groupIds), loadUserNames(ownerIds));
    }

    /** 新增或修改设备 */
    @Transactional(rollbackFor = Exception.class)
    public void saveDevice(DeviceSaveRequest req) {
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
        if (req.getOwnerId() != null) {
            requireUser(req.getOwnerId());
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
            entity.setOwnerId(req.getOwnerId());
            entity.setGroupId(req.getGroupId());
            entity.setStatus(status == null ? 0 : status);
            deviceMapper.insert(entity);
            syncOwnerBinding(entity.getId(), entity.getOwnerId());
            return;
        }

        Device existing = requireDevice(req.getId());
        LambdaUpdateWrapper<Device> update = new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, req.getId())
                .set(Device::getDeviceNo, deviceNo)
                .set(Device::getDeviceName, trimToNull(req.getDeviceName()))
                .set(Device::getImei, imei)
                .set(Device::getModel, trimToNull(req.getModel()))
                .set(Device::getSimNo, trimToNull(req.getSimNo()))
                .set(Device::getFirmwareVersion, trimToNull(req.getFirmwareVersion()))
                .set(Device::getOwnerId, req.getOwnerId())
                .set(Device::getGroupId, req.getGroupId())
                .set(Device::getStatus, status == null ? existing.getStatus() : status);
        // 令牌留空表示不修改
        if (token != null) {
            update.set(Device::getMqttToken, token);
        }
        deviceMapper.update(null, update);
        syncOwnerBinding(req.getId(), req.getOwnerId());
    }

    /** 删除设备（逻辑删除），并清理用户绑定关系 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteDevice(Long id) {
        requireDevice(id);
        deviceMapper.deleteById(id);
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, id));
    }

    /** 修改设备状态 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || status < 0 || status > 3) {
            throw new BusinessException("设备状态只能为 0(离线)、1(在线)、2(故障)、3(停用)");
        }
        requireDevice(id);
        deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, id)
                .set(Device::getStatus, status));
    }

    /** 重置 MQTT 上报令牌，返回新令牌明文（仅本次返回） */
    public String resetToken(Long id) {
        requireDevice(id);
        String token = generateToken();
        deviceMapper.update(null, new LambdaUpdateWrapper<Device>()
                .eq(Device::getId, id)
                .set(Device::getMqttToken, token));
        return token;
    }

    /** 查询设备绑定用户（含所有者与被授权查看） */
    public List<DeviceUserVO> listDeviceUsers(Long id) {
        requireDevice(id);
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
    public void assignDeviceUsers(Long id, List<Long> userIds) {
        Device device = requireDevice(id);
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
            userDeviceMapper.insert(new UserDevice(userId, id, 2));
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
        // 新所有者若此前是“被授权查看”关系，先移除避免唯一键冲突
        userDeviceMapper.delete(new LambdaQueryWrapper<UserDevice>()
                .eq(UserDevice::getDeviceId, deviceId)
                .eq(UserDevice::getUserId, ownerId));
        userDeviceMapper.insert(new UserDevice(ownerId, deviceId, 1));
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
