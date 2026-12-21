package com.example.position.service;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import com.example.position.common.BusinessException;
import com.example.position.config.CaptchaProperties;
import com.example.position.vo.CaptchaVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

/**
 * 登录图形验证码服务
 * <p>使用 Hutool 生成 4 位字母数字干扰线图片，答案以小写形式写入 Redis（键 captcha:login:{captchaId}，带过期时间）。
 * 校验时通过 GETDEL 原子取出并删除，保证同一验证码只能校验一次；登录校验忽略大小写。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CaptchaService {

    private static final String CAPTCHA_KEY_PREFIX = "captcha:login:";
    private static final String RATE_LIMIT_KEY_PREFIX = "captcha:rate-limit:";
    private static final String UNAVAILABLE_MESSAGE = "验证码服务暂不可用，请稍后重试";

    private final StringRedisTemplate stringRedisTemplate;
    private final CaptchaProperties captchaProperties;

    /**
     * 生成图形验证码并写入 Redis
     *
     * @param ip 客户端 IP，用于获取频次限制
     */
    public CaptchaVO create(String ip) {
        try {
            checkRateLimit(ip);

            // 使用 LineCaptcha（干扰线 + 噪点）；ShearCaptcha 会带整块扭曲色块，视觉遮挡明显
            LineCaptcha captcha = CaptchaUtil.createLineCaptcha(
                    captchaProperties.getWidth(), captchaProperties.getHeight(),
                    captchaProperties.getLength(), 12);
            String captchaId = UUID.randomUUID().toString().replace("-", "");
            stringRedisTemplate.opsForValue().set(
                    CAPTCHA_KEY_PREFIX + captchaId,
                    captcha.getCode().toLowerCase(Locale.ROOT),
                    Duration.ofSeconds(captchaProperties.getExpireSeconds()));

            return CaptchaVO.builder()
                    .captchaId(captchaId)
                    .image("data:image/png;base64," + captcha.getImageBase64())
                    .expireSeconds(captchaProperties.getExpireSeconds())
                    .build();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("生成图形验证码失败", e);
            throw new BusinessException(503, UNAVAILABLE_MESSAGE);
        }
    }

    /**
     * 校验验证码：忽略大小写，无论对错都会消费掉当前验证码
     */
    public void verify(String captchaId, String captchaCode) {
        if (!captchaProperties.isEnabled()) {
            return;
        }
        if (!StringUtils.hasText(captchaId)) {
            throw new BusinessException(400, "验证码已失效，请刷新后重试");
        }
        if (!StringUtils.hasText(captchaCode)) {
            throw new BusinessException(400, "请输入验证码");
        }

        String expected;
        try {
            // GETDEL 原子取出并删除，保证同一验证码只能校验一次，防止重放
            expected = stringRedisTemplate.opsForValue().getAndDelete(CAPTCHA_KEY_PREFIX + captchaId.trim());
        } catch (Exception e) {
            log.error("校验图形验证码失败：读取 Redis 异常", e);
            throw new BusinessException(503, UNAVAILABLE_MESSAGE);
        }

        if (expected == null || !expected.equalsIgnoreCase(captchaCode.trim())) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
    }

    /**
     * 同一 IP 每分钟获取次数限制（Redis 固定窗口计数）
     */
    private void checkRateLimit(String ip) {
        int maxPerMinute = captchaProperties.getMaxPerMinute();
        if (maxPerMinute <= 0 || !StringUtils.hasText(ip)) {
            return;
        }
        String key = RATE_LIMIT_KEY_PREFIX + ip;
        Long count = stringRedisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            stringRedisTemplate.expire(key, Duration.ofMinutes(1));
        }
        if (count != null && count > maxPerMinute) {
            throw new BusinessException(429, "验证码获取过于频繁，请稍后再试");
        }
    }
}
