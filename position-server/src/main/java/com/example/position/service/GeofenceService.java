package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.GeofenceQuery;
import com.example.position.dto.GeofenceSaveRequest;
import com.example.position.entity.Geofence;
import com.example.position.entity.SysUser;
import com.example.position.mapper.GeofenceMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.vo.GeofenceVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 围栏管理服务：围栏增删改查、启停
 */
@Service
@RequiredArgsConstructor
public class GeofenceService {

    private final GeofenceMapper geofenceMapper;
    private final SysUserMapper userMapper;

    /** 分页查询围栏 */
    public PageResult<GeofenceVO> pageGeofences(GeofenceQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        String keyword = trimToNull(query.getKeyword());
        LambdaQueryWrapper<Geofence> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(keyword), Geofence::getFenceName, keyword)
                .eq(query.getFenceType() != null, Geofence::getFenceType, query.getFenceType())
                .eq(query.getStatus() != null, Geofence::getStatus, query.getStatus())
                .eq(query.getUserId() != null, Geofence::getUserId, query.getUserId())
                .orderByDesc(Geofence::getId);

        Page<Geofence> page = geofenceMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Geofence> records = page.getRecords();
        Map<Long, String> userNames = loadUserNames(records.stream()
                .map(Geofence::getUserId).filter(Objects::nonNull).collect(Collectors.toSet()));

        return new PageResult<>(
                records.stream().map(g -> toVO(g, userNames)).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /** 围栏详情 */
    public GeofenceVO getGeofence(Long id) {
        Geofence geofence = requireGeofence(id);
        Set<Long> userIds = geofence.getUserId() == null ? Set.of() : Set.of(geofence.getUserId());
        return toVO(geofence, loadUserNames(userIds));
    }

    /** 新增或修改围栏 */
    public void saveGeofence(GeofenceSaveRequest req) {
        String fenceName = req.getFenceName().trim();
        Integer fenceType = req.getFenceType();
        if (fenceType == null || (fenceType != 1 && fenceType != 2)) {
            throw new BusinessException("围栏类型只能为 1(圆形) 或 2(多边形)");
        }
        Integer alertType = req.getAlertType();
        if (alertType == null || alertType < 1 || alertType > 3) {
            throw new BusinessException("告警方式只能为 1(进入)、2(离开)、3(进出都告警)");
        }
        requireUser(req.getUserId());

        // 圆形需要圆心和半径，多边形需要顶点坐标
        BigDecimal centerLng = trimScale(req.getCenterLng());
        BigDecimal centerLat = trimScale(req.getCenterLat());
        Integer radius = req.getRadius();
        String points = trimToNull(req.getPoints());
        if (fenceType == 1) {
            if (centerLng == null || centerLat == null || radius == null || radius <= 0) {
                throw new BusinessException("圆形围栏必须填写圆心经纬度和大于0的半径");
            }
            validateLngLat(centerLng, centerLat);
            points = null;
        } else {
            if (!StringUtils.hasText(points)) {
                throw new BusinessException("多边形围栏必须填写顶点坐标");
            }
            centerLng = null;
            centerLat = null;
            radius = null;
        }

        Integer status = req.getStatus() == null ? 1 : req.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException("状态值只能为 1(启用) 或 0(停用)");
        }

        if (req.getId() == null) {
            Geofence entity = new Geofence();
            entity.setFenceName(fenceName);
            entity.setUserId(req.getUserId());
            entity.setFenceType(fenceType);
            entity.setCenterLng(centerLng);
            entity.setCenterLat(centerLat);
            entity.setRadius(radius);
            entity.setPoints(points);
            entity.setAlertType(alertType);
            entity.setStatus(status);
            geofenceMapper.insert(entity);
            return;
        }

        requireGeofence(req.getId());
        geofenceMapper.update(null, new LambdaUpdateWrapper<Geofence>()
                .eq(Geofence::getId, req.getId())
                .set(Geofence::getFenceName, fenceName)
                .set(Geofence::getUserId, req.getUserId())
                .set(Geofence::getFenceType, fenceType)
                .set(Geofence::getCenterLng, centerLng)
                .set(Geofence::getCenterLat, centerLat)
                .set(Geofence::getRadius, radius)
                .set(Geofence::getPoints, points)
                .set(Geofence::getAlertType, alertType)
                .set(Geofence::getStatus, status));
    }

    /** 删除围栏 */
    public void deleteGeofence(Long id) {
        requireGeofence(id);
        geofenceMapper.deleteById(id);
    }

    /** 启用/停用围栏 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值只能为 1(启用) 或 0(停用)");
        }
        requireGeofence(id);
        geofenceMapper.update(null, new LambdaUpdateWrapper<Geofence>()
                .eq(Geofence::getId, id)
                .set(Geofence::getStatus, status));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private Geofence requireGeofence(Long id) {
        Geofence geofence = geofenceMapper.selectById(id);
        if (geofence == null) {
            throw new BusinessException(404, "围栏不存在");
        }
        return geofence;
    }

    private void requireUser(Long id) {
        if (id == null || userMapper.selectById(id) == null) {
            throw new BusinessException("所属用户不存在");
        }
    }

    private void validateLngLat(BigDecimal lng, BigDecimal lat) {
        if (lng.compareTo(new BigDecimal("-180")) < 0 || lng.compareTo(new BigDecimal("180")) > 0) {
            throw new BusinessException("经度必须在 -180 ~ 180 之间");
        }
        if (lat.compareTo(new BigDecimal("-90")) < 0 || lat.compareTo(new BigDecimal("90")) > 0) {
            throw new BusinessException("纬度必须在 -90 ~ 90 之间");
        }
    }

    private Map<Long, String> loadUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, GeofenceService::displayName, (a, b) -> a));
    }

    private GeofenceVO toVO(Geofence g, Map<Long, String> userNames) {
        GeofenceVO vo = new GeofenceVO();
        vo.setId(g.getId());
        vo.setFenceName(g.getFenceName());
        vo.setUserId(g.getUserId());
        vo.setUserName(g.getUserId() == null ? null : userNames.get(g.getUserId()));
        vo.setFenceType(g.getFenceType());
        vo.setCenterLng(g.getCenterLng());
        vo.setCenterLat(g.getCenterLat());
        vo.setRadius(g.getRadius());
        vo.setPoints(g.getPoints());
        vo.setAlertType(g.getAlertType());
        vo.setStatus(g.getStatus());
        vo.setCreatedAt(g.getCreatedAt());
        vo.setUpdatedAt(g.getUpdatedAt());
        return vo;
    }

    private static String displayName(SysUser user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private BigDecimal trimScale(BigDecimal value) {
        return value == null ? null : value.setScale(7, java.math.RoundingMode.HALF_UP);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) return 10;
        return Math.min(pageSize, 100);
    }
}
