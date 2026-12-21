package com.example.position.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 登录图形验证码配置（前缀 captcha）
 */
@Data
@Component
@ConfigurationProperties(prefix = "captcha")
public class CaptchaProperties {

    /** 是否启用登录图形验证码（关闭后登录不再校验验证码，用于本地调试或应急降级） */
    private boolean enabled = true;

    /** 验证码有效期（秒） */
    private int expireSeconds = 300;

    /** 验证码字符个数 */
    private int length = 4;

    /** 图片宽度（像素） */
    private int width = 120;

    /** 图片高度（像素） */
    private int height = 40;

    /** 同一 IP 每分钟最多获取验证码次数（0 表示不限制） */
    private int maxPerMinute = 30;
}
