package com.example.position.vo;

import lombok.Data;

/**
 * 设备绑定用户展示对象
 */
@Data
public class DeviceUserVO {

    private Long userId;
    private String username;
    private String nickname;
    /** 关系: 1拥有 2被授权查看 */
    private Integer relationType;
}
