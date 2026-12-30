package com.example.position.security;

import com.example.position.common.BusinessException;
import com.example.position.entity.SysUser;
import com.example.position.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 当前登录用户解析器
 * <p>从请求头 Authorization: Bearer &lt;token&gt; 解析 JWT，校验签名/过期时间/会话版本号，
 * 并加载对应的有效用户。用于需要“当前用户”上下文的接口（如个人中心）。</p>
 */
@Component
@RequiredArgsConstructor
public class CurrentUserResolver {

    private static final String BEARER_PREFIX = "Bearer ";

    /** 请求级缓存键：同一请求内多次解析复用已校验用户，避免重复查库与重复解析 JWT */
    private static final String ATTR_CURRENT_USER = CurrentUserResolver.class.getName() + ".currentUser";

    private final JwtUtil jwtUtil;
    private final SysUserMapper userMapper;

    /**
     * 解析并校验当前登录用户，未登录/令牌失效/被顶下线均抛出 401 业务异常
     */
    public SysUser requireCurrentUser(HttpServletRequest request) {
        Object cached = request.getAttribute(ATTR_CURRENT_USER);
        if (cached instanceof SysUser cachedUser) {
            return cachedUser;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw new BusinessException(401, "未登录或登录已过期");
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }

        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException e) {
            throw new BusinessException(401, "登录凭证无效，请重新登录");
        }

        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在或已被删除");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(401, "账号已被禁用，请联系管理员");
        }

        int tokenVersion = JwtUtil.getSessionVersion(claims);
        int dbVersion = user.getSessionVersion() == null ? 0 : user.getSessionVersion();
        if (tokenVersion != dbVersion) {
            throw new BusinessException(401, "账号已在其他设备登录");
        }
        request.setAttribute(ATTR_CURRENT_USER, user);
        return user;
    }
}
