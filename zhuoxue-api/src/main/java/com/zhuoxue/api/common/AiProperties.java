package com.zhuoxue.api.common;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 分析服务配置项，对应 application.yaml 中的 ai 段。
 */
@Data
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** AI 服务地址 */
    private String baseUrl = "http://127.0.0.1:8000";

    /** 错题分析接口路径 */
    private String analyzePath = "/analyze";

    private String generatePath = "/generate";

    /** 连接超时（秒） */
    private int connectTimeoutSeconds = 5;

    /** 读取超时（秒） */
    private int readTimeoutSeconds = 60;
}