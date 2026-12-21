package com.example.position.security;

/**
 * 当前请求的数据范围：超级管理员可查看全部数据，普通用户仅能查看/操作自己的数据
 *
 * @param userId 当前登录用户 ID
 * @param admin  是否超级管理员
 */
public record DataScope(Long userId, boolean admin) {
}
