package com.example.position.security;

import com.example.position.annotation.RequirePerm;
import com.example.position.common.BusinessException;
import com.example.position.entity.SysUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * 全局接口鉴权拦截器：
 * <ol>
 *     <li>白名单接口（登录/注册/验证码/退出、健康检查、接口文档、头像文件读取）直接放行；</li>
 *     <li>其余接口默认必须登录：解析 JWT 并校验签名/过期/账号状态/会话版本号，失败返回 401；</li>
 *     <li>接口（或所在 Controller 类）标注 {@link RequirePerm} 时，校验用户是否拥有任一所需权限标识；
 *         超级管理员自动放行，普通用户通过角色-权限关联实时计算，缺少权限返回 403。</li>
 * </ol>
 * <p>权限数据不放进 JWT，每次请求实时计算（请求内缓存），角色/权限变更后立即生效。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermInterceptor implements HandlerInterceptor {

    /** 无需登录即可访问的接口白名单（路径不含 context-path） */
    private static final List<String> WHITELIST_PATTERNS = List.of(
            "/auth/**",
            "/health",
            "/error",
            // SSE 推送连接：EventSource 无法携带 Authorization 头，改由一次性票据在 Controller 内校验
            "/push/stream",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/webjars/**"
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    private final CurrentUserResolver currentUserResolver;
    private final DataScopeHelper dataScopeHelper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // CORS 预检请求不带令牌
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        String path = resolvePath(request);
        if (isWhitelisted(path)) {
            return true;
        }
        // 文件读取允许匿名访问头像桶（img 标签无法携带 Authorization 头），非头像文件由 Controller 校验登录
        if ("GET".equalsIgnoreCase(request.getMethod()) && pathMatcher.match("/file/*", path)) {
            return true;
        }

        // 默认要求登录：JWT 校验失败会抛出 401 业务异常，由全局异常处理器统一返回
        SysUser user = currentUserResolver.requireCurrentUser(request);

        RequirePerm requirePerm = handlerMethod.getMethodAnnotation(RequirePerm.class);
        if (requirePerm == null) {
            requirePerm = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequirePerm.class);
        }
        if (requirePerm == null) {
            // 未声明权限标识的接口仅要求登录
            return true;
        }
        String[] requiredCodes = requirePerm.value();
        if (requiredCodes.length == 0) {
            return true;
        }
        dataScopeHelper.requireAnyPermission(request, user, requiredCodes);
        return true;
    }

    /** 去掉 context-path 后的请求路径 */
    private String resolvePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private boolean isWhitelisted(String path) {
        for (String pattern : WHITELIST_PATTERNS) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }
}
