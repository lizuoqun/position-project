package com.example.position.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.position.common.BusinessException;
import com.example.position.dto.LoginRequest;
import com.example.position.dto.RegisterRequest;
import com.example.position.entity.SysLoginLog;
import com.example.position.entity.SysRole;
import com.example.position.entity.SysUser;
import com.example.position.entity.SysUserRole;
import com.example.position.mapper.SysLoginLogMapper;
import com.example.position.mapper.SysRoleMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.mapper.SysUserRoleMapper;
import com.example.position.security.JwtUtil;
import com.example.position.vo.LoginVO;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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
    private static final int EVENT_LOGOUT = 2;

    private static final String BEARER_PREFIX = "Bearer ";

    /** 注册后默认分配的角色编码：普通用户 */
    private static final String DEFAULT_ROLE_CODE = "USER";
    private static final String BUILTIN_ADMIN = "admin";

    private final SysUserMapper userMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final JwtUtil jwtUtil;
    private final com.example.position.security.DataScopeHelper dataScopeHelper;
    private final CaptchaService captchaService;

    /**
     * 账号密码登录
     * <p>先校验图形验证码（一次性消费，失败也记登录日志），再校验账号密码；
     * 登录成功会原子递增 session_version，旧令牌因版本不一致失效，实现新登录踢掉旧登录</p>
     */
    public LoginVO login(LoginRequest request, String ip, String userAgent) {
        long startNanos = System.nanoTime();
        String username = request.getUsername().trim();

        // 图形验证码先于密码校验，挡住批量撞库并避免无谓的 BCrypt 计算
        try {
            captchaService.verify(request.getCaptchaId(), request.getCaptchaCode());
        } catch (BusinessException e) {
            saveLoginLog(null, username, ip, userAgent, EVENT_LOGIN, 0, e.getMessage(), elapsedMs(startNanos));
            throw e;
        }

        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));

        if (user == null || !BCrypt.checkpw(request.getPassword(), user.getPasswordHash())) {
            saveLoginLog(user == null ? null : user.getId(), username, ip, userAgent, EVENT_LOGIN, 0, "账号或密码错误", elapsedMs(startNanos));
            throw new BusinessException(400, "账号或密码错误");
        }

        if (user.getStatus() == null || user.getStatus() != 1) {
            saveLoginLog(user.getId(), username, ip, userAgent, EVENT_LOGIN, 0, "账号已被禁用", elapsedMs(startNanos));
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
        saveLoginLog(user.getId(), username, ip, userAgent, EVENT_LOGIN, 1, "登录成功", elapsedMs(startNanos));

        return LoginVO.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpireSeconds())
                .userId(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .admin(dataScopeHelper.isSuperAdmin(user.getId()))
                .permCodes(dataScopeHelper.listPermCodes(user.getId()))
                .build();
    }

    /**
     * 退出登录：使当前令牌立即失效并记录登出日志
     * <p>通过会话版本号 +1 实现服务端失效，当前令牌后续请求会在 {@code CurrentUserResolver}
     * 中因版本不一致返回 401。幂等且不误踢：令牌缺失、非法、过期，或令牌版本已落后
     * （此前已被新登录顶下线）时静默返回成功；仅当令牌版本与库中一致时才递增版本，
     * 避免旧令牌退出误踢同一账号的新登录会话。</p>
     */
    public void logout(String authorization, String ip, String userAgent) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith(BEARER_PREFIX)) {
            return;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return;
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            // 令牌已过期或非法，会话本身已无效，直接按退出成功处理
            return;
        }

        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException e) {
            return;
        }

        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            return;
        }

        int tokenVersion = JwtUtil.getSessionVersion(claims);
        int dbVersion = user.getSessionVersion() == null ? 0 : user.getSessionVersion();
        if (tokenVersion != dbVersion) {
            // 已被新登录顶下线，不能再次递增版本号，否则会踢掉新会话
            return;
        }

        int updated = userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .eq(SysUser::getSessionVersion, dbVersion)
                .setSql("session_version = session_version + 1"));
        if (updated > 0) {
            saveLoginLog(userId, user.getUsername(), ip, userAgent, EVENT_LOGOUT, 1, "退出登录", null);
        }
    }

    /**
     * 用户自助注册
     * <p>两次密码须一致；账号、手机号唯一（含已逻辑删除记录，避免唯一索引冲突）；
     * 密码 BCrypt 加密；新用户默认启用并分配「普通用户」角色。注册不签发令牌，需用户自行登录。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        String username = request.getUsername().trim();

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }
        if (BUILTIN_ADMIN.equalsIgnoreCase(username)) {
            throw new BusinessException("该账号不允许注册");
        }
        if (userMapper.countUsernameIncludeDeleted(username, 0L) > 0) {
            throw new BusinessException("账号已被注册：" + username);
        }

        String phone = trimToNull(request.getPhone());
        if (phone != null && userMapper.countPhoneIncludeDeleted(phone, 0L) > 0) {
            throw new BusinessException("手机号已被注册：" + phone);
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(BCrypt.hashpw(request.getPassword()));
        // 昵称留空时用账号兜底，避免个人信息展示为空
        String nickname = trimToNull(request.getNickname());
        user.setNickname(nickname != null ? nickname : username);
        user.setPhone(phone);
        user.setEmail(trimToNull(request.getEmail()));
        user.setStatus(1);
        user.setSessionVersion(0);
        user.setDeleted(0);
        userMapper.insert(user);

        // 分配默认角色；若未配置「普通用户」角色则跳过，不影响注册主流程
        SysRole defaultRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, DEFAULT_ROLE_CODE));
        if (defaultRole != null) {
            userRoleMapper.insert(new SysUserRole(user.getId(), defaultRole.getId()));
        }
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    /**
     * 记录登录日志；日志写入失败不影响主流程
     *
     * @param costMs 登录接口耗时(毫秒)，非登录事件传 null
     */
    private void saveLoginLog(Long userId, String username, String ip, String userAgent,
                              int eventType, int status, String msg, Integer costMs) {
        try {
            SysLoginLog loginLog = new SysLoginLog();
            loginLog.setUserId(userId);
            loginLog.setUsername(username);
            loginLog.setIp(ip);
            loginLog.setUserAgent(truncate(userAgent, 255));
            loginLog.setEventType(eventType);
            loginLog.setStatus(status);
            loginLog.setMsg(msg);
            loginLog.setCostMs(costMs);
            loginLog.setLoginTime(LocalDateTime.now());
            loginLogMapper.insert(loginLog);
        } catch (Exception e) {
            log.warn("记录登录日志失败: {}", e.getMessage());
        }
    }

    /** 计算从 startNanos 到当前的耗时(毫秒) */
    private int elapsedMs(long startNanos) {
        return (int) Math.max(0, (System.nanoTime() - startNanos) / 1_000_000L);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
