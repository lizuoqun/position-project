package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.position.common.BusinessException;
import com.example.position.dto.DeviceGroupSaveRequest;
import com.example.position.entity.Device;
import com.example.position.entity.DeviceGroup;
import com.example.position.entity.SysUser;
import com.example.position.mapper.DeviceGroupMapper;
import com.example.position.mapper.DeviceMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.vo.DeviceGroupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 设备分组服务：分组树维护、设备数量统计
 */
@Service
@RequiredArgsConstructor
public class DeviceGroupService {

    private final DeviceGroupMapper groupMapper;
    private final DeviceMapper deviceMapper;
    private final SysUserMapper userMapper;

    /** 全部分组（扁平列表，按父级、排序、ID 排序，前端自行组树） */
    public List<DeviceGroupVO> listAll() {
        List<DeviceGroup> groups = groupMapper.selectList(new LambdaQueryWrapper<DeviceGroup>()
                .orderByAsc(DeviceGroup::getParentId)
                .orderByAsc(DeviceGroup::getSort)
                .orderByAsc(DeviceGroup::getId));

        List<Long> ownerIds = groups.stream().map(DeviceGroup::getOwnerId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, String> userNameMap = ownerIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(ownerIds).stream()
                .collect(Collectors.toMap(SysUser::getId, DeviceGroupService::displayName));

        // 统计各分组直属设备数量（select 仅取 group_id，逻辑删除自动过滤）
        Map<Long, Long> countMap = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                        .select(Device::getGroupId)
                        .isNotNull(Device::getGroupId))
                .stream()
                .collect(Collectors.groupingBy(Device::getGroupId, Collectors.counting()));

        return groups.stream().map(group -> toVO(group,
                group.getOwnerId() == null ? null : userNameMap.get(group.getOwnerId()),
                countMap.getOrDefault(group.getId(), 0L))).toList();
    }

    /** 新增或修改分组 */
    @Transactional(rollbackFor = Exception.class)
    public void saveGroup(DeviceGroupSaveRequest req) {
        String groupName = req.getGroupName().trim();
        long parentId = req.getParentId() == null || req.getParentId() < 0 ? 0L : req.getParentId();
        validateParent(req.getId(), parentId);

        Long duplicated = groupMapper.selectCount(new LambdaQueryWrapper<DeviceGroup>()
                .eq(DeviceGroup::getParentId, parentId)
                .eq(DeviceGroup::getGroupName, groupName)
                .ne(req.getId() != null, DeviceGroup::getId, req.getId()));
        if (duplicated != null && duplicated > 0) {
            throw new BusinessException("同级分组下已存在同名分组：" + groupName);
        }
        if (req.getOwnerId() != null) {
            SysUser owner = userMapper.selectById(req.getOwnerId());
            if (owner == null) {
                throw new BusinessException("所属用户不存在");
            }
        }
        int sort = req.getSort() == null ? 0 : req.getSort();

        if (req.getId() == null) {
            DeviceGroup entity = new DeviceGroup();
            entity.setGroupName(groupName);
            entity.setOwnerId(req.getOwnerId());
            entity.setParentId(parentId);
            entity.setSort(sort);
            groupMapper.insert(entity);
            return;
        }

        requireGroup(req.getId());
        // 显式 set，支持清空可空的所属用户
        groupMapper.update(null, new LambdaUpdateWrapper<DeviceGroup>()
                .eq(DeviceGroup::getId, req.getId())
                .set(DeviceGroup::getGroupName, groupName)
                .set(DeviceGroup::getOwnerId, req.getOwnerId())
                .set(DeviceGroup::getParentId, parentId)
                .set(DeviceGroup::getSort, sort));
    }

    /** 删除分组：存在子分组或设备时拒绝 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteGroup(Long id) {
        requireGroup(id);
        Long children = groupMapper.selectCount(new LambdaQueryWrapper<DeviceGroup>()
                .eq(DeviceGroup::getParentId, id));
        if (children != null && children > 0) {
            throw new BusinessException("该分组下存在子分组，请先删除子分组");
        }
        Long devices = deviceMapper.selectCount(new LambdaQueryWrapper<Device>()
                .eq(Device::getGroupId, id));
        if (devices != null && devices > 0) {
            throw new BusinessException("该分组下存在设备，请先移出设备");
        }
        groupMapper.deleteById(id);
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private DeviceGroup requireGroup(Long id) {
        DeviceGroup group = groupMapper.selectById(id);
        if (group == null) {
            throw new BusinessException(404, "设备分组不存在");
        }
        return group;
    }

    /** 校验上级分组：不能是自己或自己的子孙，非顶级时上级必须存在 */
    private void validateParent(Long selfId, long parentId) {
        if (parentId == 0L) {
            return;
        }
        if (selfId != null && selfId == parentId) {
            throw new BusinessException("上级分组不能是自己");
        }
        if (groupMapper.selectById(parentId) == null) {
            throw new BusinessException("上级分组不存在");
        }
        if (selfId == null) {
            return;
        }
        Long cursor = parentId;
        int guard = 0;
        while (cursor != null && cursor != 0L && guard++ < 1000) {
            if (selfId.equals(cursor)) {
                throw new BusinessException("上级分组不能是自己的子分组");
            }
            DeviceGroup node = groupMapper.selectById(cursor);
            if (node == null) {
                break;
            }
            cursor = node.getParentId();
        }
    }

    private DeviceGroupVO toVO(DeviceGroup group, String ownerName, long deviceCount) {
        DeviceGroupVO vo = new DeviceGroupVO();
        vo.setId(group.getId());
        vo.setGroupName(group.getGroupName());
        vo.setOwnerId(group.getOwnerId());
        vo.setOwnerName(ownerName);
        vo.setParentId(group.getParentId());
        vo.setSort(group.getSort());
        vo.setDeviceCount(deviceCount);
        vo.setCreatedAt(group.getCreatedAt());
        vo.setUpdatedAt(group.getUpdatedAt());
        return vo;
    }

    private static String displayName(SysUser user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }
}
