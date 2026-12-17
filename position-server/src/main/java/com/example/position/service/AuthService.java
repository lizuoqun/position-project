package com.example.position.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.position.common.BusinessException;
import com.example.position.dto.LoginRequest;
import com.example.position.entity.SysLoginLog;
import com.example.position.entity.SysUser;
import com.example.position.mapper.SysLoginLogMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.security.JwtUtil;
import com.example.position.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 认证服务：登录校验、JWT 签发、登录日志、单点登录版本号递增
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** 登录日志事件类型 */
    private static final int EVENT_LOGIN = 1;

    private final SysUserMapper userMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final JwtUtil jwtUtil;

    /**
     * 账号密码登录
     * <p>登录成功会原子递增 session_version，旧令牌因版本不一致失效，实现新登录踢掉旧登录</p>
     */
    public LoginVO login(LoginRequest request, String ip, String userAgent) {
        String username = request.getUsername().trim();

        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));

        if (user == null || !BCrypt.checkpw(request.getPassword(), user.getPasswordHash())) {
            saveLoginLog(user == null ? null : user.getId(), username, ip, userAgent, 0, "账号或密码错误");
            throw new BusinessException(400, "账号或密码错误");
        }

        if (user.getStatus() == null || user.getStatus() != 1) {
            saveLoginLog(user.getId(), username, ip, userAgent, 0, "账号已被禁用");
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        // 版本号 +1，使该用户此前签发的所有令牌失效（单点登录踢下线）
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .setSql("session_version = session_version + 1")
                .set(SysUser::getLastLoginIp, ip)
                .set(SysUser::getLastLoginTime, LocalDateTime.now()));

        // 重新查询拿到递增后的版本号
        SysUser latest = userMapper.selectById(user.getId());
        int newSessionVersion = latest.getSessionVersion() == null ? 0 : latest.getSessionVersion();

        String token = jwtUtil.createToken(user.getId(), user.getUsername(), newSessionVersion);
        saveLoginLog(user.getId(), username, ip, userAgent, 1, "登录成功");

        return LoginVO.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpireSeconds())
                .userId(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .build();
    }

    /**
     * 记录登录日志；日志写入失败不影响主流程
     */
    private void saveLoginLog(Long userId, String username, String ip, String userAgent, int status, String msg) {
        try {
            SysLoginLog loginLog = new SysLoginLog();
            loginLog.setUserId(userId);
            loginLog.setUsername(username);
            loginLog.setIp(ip);
            loginLog.setUserAgent(truncate(userAgent, 255));
            loginLog.setEventType(EVENT_LOGIN);
            loginLog.setStatus(status);
            loginLog.setMsg(msg);
            loginLog.setLoginTime(LocalDateTime.now());
            loginLogMapper.insert(loginLog);
        } catch (Exception e) {
            log.warn("记录登录日志失败: {}", e.getMessage());
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
