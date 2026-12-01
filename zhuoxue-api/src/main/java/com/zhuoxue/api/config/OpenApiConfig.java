package com.zhuoxue.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 接口文档配置（springdoc + knife4j）。
 *
 * <p>Knife4j 页面：http://localhost:8080/doc.html
 * 原生 Swagger UI：http://localhost:8080/swagger-ui.html</p>
 */
@Configuration
public class OpenApiConfig {

    /** 全局鉴权方案名称，Controller 上通过 @SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME_NAME) 引用 */
    public static final String SECURITY_SCHEME_NAME = "Authorization";

    /**
     * 构建 OpenAPI 描述对象，决定接口文档的标题、说明、服务器地址以及全局鉴权方式。
     *
     * <p>这里注册了一个基于 HTTP Bearer 的安全方案：在 Knife4j / Swagger UI 中点击
     * 「Authorize」填入登录返回的 token 后，调试接口时会自动在请求头加上
     * {@code Authorization: Bearer <token>}。</p>
     *
     * @return OpenAPI 配置对象
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("琢学错题本 API")
                        .version("1.0.0")
                        .description("""
                                琢学错题本后端接口文档。

                                1. 除登录、注册、短信验证码接口外，其余接口都需要在请求头携带 `Authorization: Bearer <token>`
                                2. 统一响应结构为 `{ code, message, data }`
                                3. 先调登录接口拿到 token，再点右上角「Authorize」填入即可在线调试
                                """)
                        .contact(new Contact().name("刘博瑞")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("本地开发环境")))
                // 注册全局 Bearer 认证方案，Swagger 调试时会自动为请求加上 Authorization 请求头
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("登录接口返回的 token")));
    }
}