package com.example.position.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档配置（springdoc-openapi）
 * <p>
 * 访问地址（context-path=/api）：
 * - Swagger UI:  http://localhost:8080/api/swagger-ui.html
 * - OpenAPI JSON: http://localhost:8080/api/v3/api-docs
 * <p>
 * 全局挂载 Bearer JWT 鉴权：页面右上角点 Authorize，填入登录接口返回的 token 即可调试需要鉴权的接口。
 * 前端实际传参格式为请求头 Authorization: Bearer &lt;token&gt;，这里配置后 Swagger 会自动拼接 Bearer 前缀。
 */
@Configuration
public class OpenApiConfig {

    /** 安全方案名称，需与 SecurityRequirement 中的名称一致 */
    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI positionOpenAPI() {
        // Bearer JWT 安全方案：scheme=bearer 时，Swagger UI 的 Authorize 框只需填 token 本身，无需手动加 "Bearer "
        SecurityScheme bearerAuth = new SecurityScheme()
                .name(SECURITY_SCHEME_NAME)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("JWT 令牌，来自 /auth/login 接口返回的 token（无需手动加 Bearer 前缀）");

        return new OpenAPI()
                .info(new Info()
                        .title("设备位置上报与实时监控平台 API")
                        .description("设备位置上报与实时监控平台后端接口文档。<br/>"
                                + "需要鉴权的接口请先调用 <code>/auth/login</code> 获取 token，"
                                + "再点击右上角 <b>Authorize</b> 填入 token。")
                        .version("v0.2"))
                // 全局启用鉴权：所有接口都会带上锁标识，Swagger UI 填一次 token 全局生效
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME, bearerAuth));
    }
}
