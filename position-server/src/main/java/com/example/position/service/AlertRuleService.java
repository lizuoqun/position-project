package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.AlertRuleQuery;
import com.example.position.dto.AlertRuleSaveRequest;
import com.example.position.entity.AlertRule;
import com.example.position.entity.SysUser;
import com.example.position.mapper.AlertRuleMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.vo.AlertRuleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 告警规则管理服务：规则增删改查、启停
 */
@Service
@RequiredArgsConstructor
public class AlertRuleService {

    private final AlertRuleMapper ruleMapper;
    private final SysUserMapper userMapper;

    /** 分页查询告警规则 */
    public PageResult<AlertRuleVO> pageRules(AlertRuleQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        String keyword = trimToNull(query.getKeyword());
        LambdaQueryWrapper<AlertRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(keyword), AlertRule::getRuleName, keyword)
                .eq(query.getAlertType() != null, AlertRule::getAlertType, query.getAlertType())
                .eq(query.getStatus() != null, AlertRule::getStatus, query.getStatus())
                .eq(query.getUserId() != null, AlertRule::getUserId, query.getUserId())
                .orderByDesc(AlertRule::getId);

        Page<AlertRule> page = ruleMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<AlertRule> records = page.getRecords();
        Map<Long, String> userNames = loadUserNames(records.stream()
                .map(AlertRule::getUserId).filter(Objects::nonNull).collect(Collectors.toSet()));

        return new PageResult<>(
                records.stream().map(r -> toVO(r, userNames)).toList(),
                page.getTotal(),
                page.getCurrent(),
                page.getSize());
    }

    /** 告警规则详情 */
    public AlertRuleVO getRule(Long id) {
        AlertRule rule = requireRule(id);
        Set<Long> userIds = rule.getUserId() == null ? Set.of() : Set.of(rule.getUserId());
        return toVO(rule, loadUserNames(userIds));
    }

    /** 新增或修改告警规则 */
    public void saveRule(AlertRuleSaveRequest req) {
        String ruleName = req.getRuleName().trim();
        Integer alertType = req.getAlertType();
        if (alertType == null || alertType < 1 || alertType > 5) {
            throw new BusinessException("告警类型只能为 1~5");
        }
        Integer deviceScope = req.getDeviceScope();
        if (deviceScope == null || (deviceScope != 1 && deviceScope != 2)) {
            throw new BusinessException("设备范围只能为 1(全部设备) 或 2(指定设备)");
        }
        requireUser(req.getUserId());

        String deviceIds = trimToNull(req.getDeviceIds());
        if (deviceScope == 2 && !StringUtils.hasText(deviceIds)) {
            throw new BusinessException("指定设备范围时必须填写设备ID列表");
        }
        if (deviceScope == 1) {
            deviceIds = null;
        }

        BigDecimal threshold = req.getThreshold() == null ? null
                : req.getThreshold().setScale(2, RoundingMode.HALF_UP);
        String noticeWay = trimToNull(req.getNoticeWay());
        Integer status = req.getStatus() == null ? 1 : req.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException("状态值只能为 1(启用) 或 0(停用)");
        }

        if (req.getId() == null) {
            AlertRule entity = new AlertRule();
            entity.setUserId(req.getUserId());
            entity.setRuleName(ruleName);
            entity.setAlertType(alertType);
            entity.setThreshold(threshold);
            entity.setDeviceScope(deviceScope);
            entity.setDeviceIds(deviceIds);
            entity.setNoticeWay(noticeWay);
            entity.setStatus(status);
            ruleMapper.insert(entity);
            return;
        }

        requireRule(req.getId());
        ruleMapper.update(null, new LambdaUpdateWrapper<AlertRule>()
                .eq(AlertRule::getId, req.getId())
                .set(AlertRule::getUserId, req.getUserId())
                .set(AlertRule::getRuleName, ruleName)
                .set(AlertRule::getAlertType, alertType)
                .set(AlertRule::getThreshold, threshold)
                .set(AlertRule::getDeviceScope, deviceScope)
                .set(AlertRule::getDeviceIds, deviceIds)
                .set(AlertRule::getNoticeWay, noticeWay)
                .set(AlertRule::getStatus, status));
    }

    /** 删除告警规则（同时解除告警记录对该规则的引用） */
    public void deleteRule(Long id) {
        requireRule(id);
        ruleMapper.deleteById(id);
    }

    /** 启用/停用告警规则 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值只能为 1(启用) 或 0(停用)");
        }
        requireRule(id);
        ruleMapper.update(null, new LambdaUpdateWrapper<AlertRule>()
                .eq(AlertRule::getId, id)
                .set(AlertRule::getStatus, status));
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private AlertRule requireRule(Long id) {
        AlertRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(404, "告警规则不存在");
        }
        return rule;
    }

    private void requireUser(Long id) {
        if (id == null || userMapper.selectById(id) == null) {
            throw new BusinessException("所属用户不存在");
        }
    }

    private Map<Long, String> loadUserNames(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, AlertRuleService::displayName, (a, b) -> a));
    }

    private AlertRuleVO toVO(AlertRule r, Map<Long, String> userNames) {
        AlertRuleVO vo = new AlertRuleVO();
        vo.setId(r.getId());
        vo.setUserId(r.getUserId());
        vo.setUserName(r.getUserId() == null ? null : userNames.get(r.getUserId()));
        vo.setRuleName(r.getRuleName());
        vo.setAlertType(r.getAlertType());
        vo.setThreshold(r.getThreshold());
        vo.setDeviceScope(r.getDeviceScope());
        vo.setDeviceIds(r.getDeviceIds());
        vo.setNoticeWay(r.getNoticeWay());
        vo.setStatus(r.getStatus());
        vo.setCreatedAt(r.getCreatedAt());
        vo.setUpdatedAt(r.getUpdatedAt());
        return vo;
    }

    private static String displayName(SysUser user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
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
