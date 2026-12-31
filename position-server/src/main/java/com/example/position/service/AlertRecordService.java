package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.AlertHandleRequest;
import com.example.position.dto.AlertRecordQuery;
import com.example.position.entity.AlertRecord;
import com.example.position.entity.Device;
import com.example.position.entity.SysUser;
import com.example.position.mapper.AlertRecordMapper;
import com.example.position.mapper.AlertRuleMapper;
import com.example.position.mapper.DeviceMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.security.DataScope;
import com.example.position.vo.AlertRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 告警记录管理服务：查询、处理/忽略、删除
 */
@Service
@RequiredArgsConstructor
public class AlertRecordService {

    private final AlertRecordMapper recordMapper;
    private final DeviceMapper deviceMapper;
    private final SysUserMapper userMapper;
    private final AlertRuleMapper ruleMapper;

    /** 分页查询告警记录（普通用户仅本人告警，忽略前端传入的 userId） */
    public PageResult<AlertRecordVO> pageRecords(AlertRecordQuery query, DataScope scope) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        String keyword = trimToNull(query.getKeyword());
        Long userIdFilter = scope != null && !scope.admin() ? scope.userId() : query.getUserId();
        LambdaQueryWrapper<AlertRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(StringUtils.hasText(keyword), w -> w.like(AlertRecord::getDeviceNo, keyword)
                        .or().like(AlertRecord::getAlertContent, keyword))
                .eq(query.getAlertType() != null, AlertRecord::getAlertType, query.getAlertType())
                .eq(query.getHandleStatus() != null, AlertRecord::getHandleStatus, query.getHandleStatus())
                .eq(query.getDeviceId() != null, AlertRecord::getDeviceId, query.getDeviceId())
                .eq(userIdFilter != null, AlertRecord::getUserId, userIdFilter)
                .ge(StringUtils.hasText(trimToNull(query.getStartTime())),
                        AlertRecord::getAlertTime, parseTime(query.getStartTime(), false))
                .le(StringUtils.hasText(trimToNull(query.getEndTime())),
                        AlertRecord::getAlertTime, parseTime(query.getEndTime(), true))
                .orderByDesc(AlertRecord::getAlertTime)
                .orderByDesc(AlertRecord::getId);

        Page<AlertRecord> page = recordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<AlertRecord> records = page.getRecords();

        Set<Long> deviceIds = records.stream().map(AlertRecord::getDeviceId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = new HashSet<>();
        Set<Long> ruleIds = new HashSet<>();
        for (AlertRecord r : records) {
            if (r.getUserId() != null) userIds.add(r.getUserId());
            if (r.getHandleUser() != null) userIds.add(r.getHandleUser());
            if (r.getRuleId() != null) ruleIds.add(r.getRuleId());
        }
        Map<Long, String> deviceNames = loadDeviceNames(deviceIds);
        Map<Long, String> userNames = loadUserNames(userIds);
        Map<Long, String> ruleNames = loadRuleNames(ruleIds);

        return new PageResult<>(
                records.stream().map(r -> toVO(r, deviceNames, userNames, ruleNames)).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /** 告警记录详情 */
    public AlertRecordVO getRecord(Long id, DataScope scope) {
        AlertRecord record = requireAccessibleRecord(id, scope);
        Set<Long> deviceIds = record.getDeviceId() == null ? Set.of() : Set.of(record.getDeviceId());
        Set<Long> userIds = new HashSet<>();
        if (record.getUserId() != null) userIds.add(record.getUserId());
        if (record.getHandleUser() != null) userIds.add(record.getHandleUser());
        Set<Long> ruleIds = record.getRuleId() == null ? Set.of() : Set.of(record.getRuleId());
        return toVO(record, loadDeviceNames(deviceIds), loadUserNames(userIds), loadRuleNames(ruleIds));
    }

    /** 批量处理/忽略告警（记录处理人ID与处理时间；普通用户仅能处理本人告警） */
    @Transactional(rollbackFor = Exception.class)
    public int handleRecords(AlertHandleRequest req, Long currentUserId, DataScope scope) {
        Integer handleStatus = req.getHandleStatus();
        if (handleStatus == null || (handleStatus != 1 && handleStatus != 2)) {
            throw new BusinessException("处理状态只能为 1(已处理) 或 2(已忽略)");
        }
        List<Long> ids = req.getIds() == null ? List.of()
                : req.getIds().stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            throw new BusinessException("请选择要处理的告警记录");
        }
        // 普通用户仅能处理本人的告警记录，越权直接拒绝
        for (Long id : ids) {
            requireAccessibleRecord(id, scope);
        }
        LocalDateTime now = LocalDateTime.now();
        String handleRemark = trimToNull(req.getHandleRemark());
        int updated = 0;
        for (Long id : ids) {
            LambdaUpdateWrapper<AlertRecord> update = new LambdaUpdateWrapper<AlertRecord>()
                    .eq(AlertRecord::getId, id)
                    .set(AlertRecord::getHandleStatus, handleStatus)
                    .set(AlertRecord::getHandleUser, currentUserId)
                    .set(AlertRecord::getHandleRemark, handleRemark)
                    .set(AlertRecord::getHandleTime, now);
            if (scope != null && !scope.admin()) {
                update.eq(AlertRecord::getUserId, scope.userId());
            }
            updated += recordMapper.update(null, update);
        }
        return updated;
    }

    /** 删除告警记录（普通用户仅能删除本人记录） */
    public void deleteRecord(Long id, DataScope scope) {
        requireAccessibleRecord(id, scope);
        recordMapper.deleteById(id);
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    /** 可访问告警记录：管理员任意，普通用户仅本人记录 */
    private AlertRecord requireAccessibleRecord(Long id, DataScope scope) {
        AlertRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(404, "告警记录不存在");
        }
        if (scope != null && !scope.admin() && !scope.userId().equals(record.getUserId())) {
            throw new BusinessException(403, "无权访问该告警记录");
        }
        return record;
    }

    private Map<Long, String> loadDeviceNames(Set<Long> deviceIds) {
        if (deviceIds.isEmpty()) return Map.of();
        return deviceMapper.selectBatchIds(deviceIds).stream()
                .collect(Collectors.toMap(Device::getId,
                        d -> StringUtils.hasText(d.getDeviceName()) ? d.getDeviceName() : d.getDeviceNo(),
                        (a, b) -> a));
    }

    private Map<Long, String> loadUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) return Map.of();
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername(),
                        (a, b) -> a));
    }

    private Map<Long, String> loadRuleNames(Set<Long> ruleIds) {
        if (ruleIds.isEmpty()) return Map.of();
        return ruleMapper.selectBatchIds(ruleIds).stream()
                .collect(Collectors.toMap(com.example.position.entity.AlertRule::getId,
                        com.example.position.entity.AlertRule::getRuleName,
                        (a, b) -> a));
    }

    private AlertRecordVO toVO(AlertRecord r, Map<Long, String> deviceNames,
                               Map<Long, String> userNames, Map<Long, String> ruleNames) {
        AlertRecordVO vo = new AlertRecordVO();
        vo.setId(r.getId());
        vo.setRuleId(r.getRuleId());
        vo.setRuleName(r.getRuleId() == null ? null : ruleNames.get(r.getRuleId()));
        vo.setUserId(r.getUserId());
        vo.setUserName(r.getUserId() == null ? null : userNames.get(r.getUserId()));
        vo.setDeviceId(r.getDeviceId());
        vo.setDeviceNo(r.getDeviceNo());
        vo.setDeviceName(r.getDeviceId() == null ? null : deviceNames.get(r.getDeviceId()));
        vo.setAlertType(r.getAlertType());
        vo.setAlertContent(r.getAlertContent());
        vo.setLng(r.getLng());
        vo.setLat(r.getLat());
        vo.setHandleStatus(r.getHandleStatus());
        vo.setHandleUser(r.getHandleUser());
        vo.setHandleUserName(r.getHandleUser() == null ? null : userNames.get(r.getHandleUser()));
        vo.setHandleRemark(r.getHandleRemark());
        vo.setHandleTime(r.getHandleTime());
        vo.setAlertTime(r.getAlertTime());
        vo.setRecoverTime(r.getRecoverTime());
        return vo;
    }

    private LocalDateTime parseTime(String value, boolean endOfDay) {
        String text = trimToNull(value);
        if (text == null) return null;
        try {
            // 兼容 "yyyy-MM-dd" 与 "yyyy-MM-dd HH:mm:ss"
            if (text.length() == 10) {
                return LocalDateTime.parse(text + (endOfDay ? "T23:59:59" : "T00:00:00"));
            }
            return LocalDateTime.parse(text.replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            throw new BusinessException("时间格式不正确：" + value);
        }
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
