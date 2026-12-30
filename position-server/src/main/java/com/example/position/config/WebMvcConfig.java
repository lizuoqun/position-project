package com.example.position.config;

import com.example.position.security.PermInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置：注册全局接口鉴权拦截器
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final PermInterceptor permInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 拦截全部请求，白名单接口在拦截器内部放行
        registry.addInterceptor(permInterceptor).addPathPatterns("/**");
    }
}
