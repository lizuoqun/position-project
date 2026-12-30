package com.example.position.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 会话校验响应（实时用户信息，不含密码、会话版本号等敏感字段）
 */
@Data
@Builder
public class SessionVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    /** 是否超级管理员（按当前角色关系实时判定） */
    private Boolean admin;

    /** 当前用户拥有的权限标识（角色/权限变更后下次会话校验即生效，供前端按钮级控制） */
    private List<String> permCodes;
}
