package com.example.position.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限标识：标注在 Controller 方法（或类）上，由全局权限拦截器 {@code PermInterceptor} 校验。
 * <p>语义：当前登录用户（超级管理员自动放行）拥有 {@link #value()} 中任意一个权限标识即通过，
 * 否则返回 403。{@code value} 为空表示仅要求登录。</p>
 * <p>权限标识来自 sys_permission.perm_code：用户 → 启用角色 → 角色权限 → 启用权限。
 * 未标注该注解的接口默认仍要求登录（白名单接口除外）。</p>
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePerm {

    /**
     * 允许访问所需的权限标识（任一满足即可），如 {@code {"device:add"}} 或
     * {@code {"monitor:view", "geofence:list"}}
     */
    String[] value() default {};
}
