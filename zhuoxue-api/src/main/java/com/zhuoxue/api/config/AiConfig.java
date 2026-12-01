package com.zhuoxue.api.config;

import com.zhuoxue.api.common.AiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * AI 分析服务的 RestClient 配置。
 */
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    /** AI 服务相关配置（服务地址、接口路径、连接/读取超时等） */
    private final AiProperties aiProperties;

    /**
     * 创建用于调用 AI 分析服务的 RestClient，并注册为 Spring Bean 供 Service 注入使用。
     *
     * <p>超时时间全部来自 AiProperties：连接超时控制建立连接阶段，读取超时控制等待
     * AI 返回结果的时间（AI 推理较慢，所以默认给到 60 秒）。</p>
     *
     * @return 已配置好基地址和超时时间的 RestClient
     */
    @Bean
    public RestClient aiRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 配置项单位是秒，这里乘以 1000 换算成 RestClient 需要的毫秒
        factory.setConnectTimeout(aiProperties.getConnectTimeoutSeconds() * 1000);
        factory.setReadTimeout(aiProperties.getReadTimeoutSeconds() * 1000);
        return RestClient.builder()
                .baseUrl(aiProperties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }
}