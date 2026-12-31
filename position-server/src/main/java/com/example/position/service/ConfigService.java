package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.ConfigQuery;
import com.example.position.dto.ConfigSaveRequest;
import com.example.position.entity.SysConfig;
import com.example.position.mapper.SysConfigMapper;
import com.example.position.vo.ConfigValueVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 系统参数配置服务：配置项增删改查 + 业务代码按配置键读取（带本地缓存）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConfigService {

    /** 配置键格式：小写字母开头，仅允许小写字母、数字、点、下划线、中划线，长度 2-128 */
    private static final Pattern KEY_PATTERN = Pattern.compile("^[a-z][a-z0-9._-]{1,127}$");

    public static final String TYPE_STRING = "STRING";
    public static final String TYPE_NUMBER = "NUMBER";
    public static final String TYPE_BOOLEAN = "BOOLEAN";
    public static final String TYPE_JSON = "JSON";

    private static final Set<String> VALUE_TYPES = Set.of(TYPE_STRING, TYPE_NUMBER, TYPE_BOOLEAN, TYPE_JSON);
    private static final String DEFAULT_GROUP = "系统";

    private final SysConfigMapper configMapper;
    private final ObjectMapper objectMapper;

    /**
     * 启用配置值缓存（configKey -> configValue）
     * <p>配置项数量少、读取频繁（登录校验、页面轮询等），写入配置时整体失效即可。</p>
     */
    private final Map<String, String> valueCache = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------
    // 管理端 CRUD
    // ------------------------------------------------------------------

    /** 分页查询系统配置 */
    public PageResult<SysConfig> page(ConfigQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<SysConfig>()
                .like(StringUtils.hasText(query.getConfigKey()), SysConfig::getConfigKey, query.getConfigKey())
                .like(StringUtils.hasText(query.getConfigName()), SysConfig::getConfigName, query.getConfigName())
                .eq(StringUtils.hasText(query.getConfigGroup()), SysConfig::getConfigGroup, query.getConfigGroup())
                .eq(query.getStatus() != null, SysConfig::getStatus, query.getStatus())
                .orderByAsc(SysConfig::getId);

        return PageResult.of(configMapper.selectPage(new Page<>(pageNum, pageSize), wrapper));
    }

    /** 根据 ID 查询配置项 */
    public SysConfig getConfig(Long id) {
        SysConfig config = configMapper.selectById(id);
        if (config == null) {
            throw new BusinessException(404, "配置项不存在");
        }
        return config;
    }

    /** 新增或修改配置项 */
    @Transactional(rollbackFor = Exception.class)
    public void save(ConfigSaveRequest req) {
        String configKey = req.getConfigKey().trim();
        if (!KEY_PATTERN.matcher(configKey).matches()) {
            throw new BusinessException("配置键需以小写字母开头，仅支持小写字母、数字、点(.)、下划线(_)、中划线(-)，长度 2-128 位");
        }
        String configName = req.getConfigName().trim();
        String configGroup = StringUtils.hasText(req.getConfigGroup()) ? req.getConfigGroup().trim() : DEFAULT_GROUP;
        if (configGroup.length() > 64) {
            throw new BusinessException("配置分组最多64字符");
        }
        String valueType = StringUtils.hasText(req.getValueType())
                ? req.getValueType().trim().toUpperCase()
                : TYPE_STRING;
        if (!VALUE_TYPES.contains(valueType)) {
            throw new BusinessException("不支持的值类型：" + valueType + "（仅支持 STRING/NUMBER/BOOLEAN/JSON）");
        }
        String configValue = normalizeValue(valueType, req.getConfigValue());
        int status = req.getStatus() == null ? 1 : req.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException("状态只能为 1(启用) 或 0(停用)");
        }
        String remark = StringUtils.hasText(req.getRemark()) ? req.getRemark().trim() : "";

        long excludeId = req.getId() == null ? 0L : req.getId();
        if (configMapper.countConfigKeyIncludeDeleted(configKey, excludeId) > 0) {
            throw new BusinessException("配置键已存在（含已删除配置）：" + configKey);
        }

        if (req.getId() == null) {
            SysConfig entity = new SysConfig();
            entity.setConfigKey(configKey);
            entity.setConfigName(configName);
            entity.setConfigValue(configValue);
            entity.setValueType(valueType);
            entity.setConfigGroup(configGroup);
            entity.setIsSystem(0);
            entity.setStatus(status);
            entity.setRemark(remark);
            configMapper.insert(entity);
        } else {
            SysConfig old = getConfig(req.getId());
            if (old.getIsSystem() != null && old.getIsSystem() == 1 && !old.getConfigKey().equals(configKey)) {
                throw new BusinessException("内置配置不允许修改配置键");
            }
            SysConfig entity = new SysConfig();
            entity.setId(req.getId());
            entity.setConfigKey(configKey);
            entity.setConfigName(configName);
            entity.setConfigValue(configValue);
            entity.setValueType(valueType);
            entity.setConfigGroup(configGroup);
            entity.setStatus(status);
            entity.setRemark(remark);
            configMapper.updateById(entity);
        }
        valueCache.clear();
    }

    /** 删除配置项（逻辑删除；内置配置不可删除） */
    public void delete(Long id) {
        SysConfig config = getConfig(id);
        if (config.getIsSystem() != null && config.getIsSystem() == 1) {
            throw new BusinessException("内置配置不允许删除，可改为停用");
        }
        configMapper.deleteById(id);
        valueCache.clear();
    }

    // ------------------------------------------------------------------
    // 读取端（业务代码 / 前端按配置键读取）
    // ------------------------------------------------------------------

    /** 读取启用状态的配置项（不存在或停用抛 404） */
    public ConfigValueVO getEnabledValue(String configKey) {
        if (!StringUtils.hasText(configKey)) {
            throw new BusinessException(400, "配置键不能为空");
        }
        String key = configKey.trim();
        SysConfig config = configMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key)
                .eq(SysConfig::getStatus, 1));
        if (config == null) {
            throw new BusinessException(404, "配置项不存在或已停用：" + key);
        }
        return new ConfigValueVO(config.getConfigKey(), config.getConfigValue(), config.getValueType());
    }

    /** 读取字符串配置（不存在/停用/值为空时返回默认值） */
    public String getString(String configKey, String defaultValue) {
        String value = getRawValue(configKey);
        return value == null ? defaultValue : value;
    }

    /** 读取整数配置（不存在/停用/无法解析为整数时返回默认值） */
    public int getInt(String configKey, int defaultValue) {
        String value = getRawValue(configKey);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("配置项 {} 的值 {} 无法解析为整数，返回默认值 {}", configKey, value, defaultValue);
            return defaultValue;
        }
    }

    /** 读取小数配置（不存在/停用/无法解析为数字时返回默认值） */
    public double getDouble(String configKey, double defaultValue) {
        String value = getRawValue(configKey);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            log.warn("配置项 {} 的值 {} 无法解析为数字，返回默认值 {}", configKey, value, defaultValue);
            return defaultValue;
        }
    }

    /** 读取布尔配置（不存在/停用/无法解析为布尔时返回默认值） */
    public boolean getBoolean(String configKey, boolean defaultValue) {
        String value = getRawValue(configKey);
        if (value == null) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase();
        if ("true".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized)) {
            return false;
        }
        log.warn("配置项 {} 的值 {} 无法解析为布尔，返回默认值 {}", configKey, value, defaultValue);
        return defaultValue;
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    /** 读取启用配置的原始字符串值（不限制值类型），不存在/停用返回 null */
    private String getRawValue(String configKey) {
        if (!StringUtils.hasText(configKey)) {
            return null;
        }
        String key = configKey.trim();
        String cached = valueCache.get(key);
        if (cached != null) {
            return cached;
        }
        SysConfig config = configMapper.selectOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key)
                .eq(SysConfig::getStatus, 1));
        if (config == null || !StringUtils.hasText(config.getConfigValue())) {
            return null;
        }
        valueCache.put(key, config.getConfigValue());
        return config.getConfigValue();
    }

    /** 校验并规范化配置值 */
    private String normalizeValue(String valueType, String rawValue) {
        String value = rawValue.trim();
        switch (valueType) {
            case TYPE_NUMBER -> {
                try {
                    new BigDecimal(value);
                } catch (NumberFormatException e) {
                    throw new BusinessException("配置值必须为数字：" + value);
                }
            }
            case TYPE_BOOLEAN -> {
                if ("true".equalsIgnoreCase(value)) {
                    return "true";
                }
                if ("false".equalsIgnoreCase(value)) {
                    return "false";
                }
                throw new BusinessException("配置值必须为 true 或 false：" + value);
            }
            case TYPE_JSON -> {
                try {
                    objectMapper.readTree(value);
                } catch (Exception e) {
                    throw new BusinessException("配置值必须为合法的 JSON");
                }
            }
            default -> {
                // STRING 不限制格式
            }
        }
        return value;
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
