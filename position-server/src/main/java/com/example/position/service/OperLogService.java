package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.PageResult;
import com.example.position.dto.OperLogQuery;
import com.example.position.entity.SysOperLog;
import com.example.position.mapper.SysOperLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 操作日志查询服务
 */
@Service
@RequiredArgsConstructor
public class OperLogService {

    private final SysOperLogMapper operLogMapper;

    /** 写入操作日志（供操作日志切面调用） */
    public void save(SysOperLog operLog) {
        operLogMapper.insert(operLog);
    }

    public PageResult<SysOperLog> page(OperLogQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<SysOperLog>()
                .like(StringUtils.hasText(query.getUsername()), SysOperLog::getUsername, query.getUsername())
                .like(StringUtils.hasText(query.getModule()), SysOperLog::getModule, query.getModule())
                .eq(StringUtils.hasText(query.getType()), SysOperLog::getType, query.getType())
                .eq(query.getStatus() != null, SysOperLog::getStatus, query.getStatus())
                .ge(query.getStartTime() != null, SysOperLog::getOperTime, query.getStartTime())
                .le(query.getEndTime() != null, SysOperLog::getOperTime, query.getEndTime())
                .orderByDesc(SysOperLog::getOperTime)
                .orderByDesc(SysOperLog::getId);

        Page<SysOperLog> page = operLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page);
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
