package com.example.position.controller;

import com.example.position.common.IpUtils;
import com.example.position.common.Result;
import com.example.position.dto.LoginRequest;
import com.example.position.dto.RegisterRequest;
import com.example.position.service.AuthService;
import com.example.position.service.CaptchaService;
import com.example.position.vo.CaptchaVO;
import com.example.position.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;

    /**
     * 获取登录图形验证码（4 位字母数字图片，答案存 Redis 5 分钟）
     */
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha(HttpServletRequest request) {
        // 按客户端 IP 限制每分钟获取次数，防止验证码接口被刷
        return Result.ok(captchaService.create(IpUtils.resolveClientIp(request)));
    }

    /**
     * 账号密码登录
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        // 统一以 IPv4 形式记录登录 IP（XFF 链首 → X-Real-IP → remoteAddr，IPv6 回环/mapped 归一为 IPv4）
        String ip = IpUtils.resolveClientIp(request);
        String userAgent = request.getHeader("User-Agent");
        return Result.ok(authService.login(loginRequest, ip, userAgent));
    }

    /**
     * 退出登录：使当前令牌失效（会话版本号 +1）
     * <p>幂等接口：令牌缺失/过期/已失效时同样返回成功，方便前端清理本地登录态</p>
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String ip = IpUtils.resolveClientIp(request);
        String userAgent = request.getHeader("User-Agent");
        authService.logout(request.getHeader("Authorization"), ip, userAgent);
        return Result.ok();
    }

    /**
     * 用户自助注册
     */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest registerRequest) {
        authService.register(registerRequest);
        return Result.ok();
    }
}
