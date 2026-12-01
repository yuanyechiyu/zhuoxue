package com.zhuoxue.api.service.impl;

import com.zhuoxue.api.common.AiProperties;
import com.zhuoxue.api.model.ai.AiAnalyzeRequest;
import com.zhuoxue.api.model.ai.AiAnalyzeResponse;
import com.zhuoxue.api.model.ai.AiGenerateRequest;
import com.zhuoxue.api.model.entity.GeneratedQuestion;
import com.zhuoxue.api.model.vo.GeneratedQuestionVO;
import com.zhuoxue.api.service.AiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * 通过 RestClient 调用 Python AI 服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private final RestClient aiRestClient;

    private final AiProperties aiProperties;

    @Override
    public AiAnalyzeResponse analyze(AiAnalyzeRequest request) {
        // baseUrl 与超时已在 AiConfig 中配置，这里只拼接具体接口路径
        log.debug("调用 AI 分析接口, path={}", aiProperties.getAnalyzePath());
        return aiRestClient.post()
                .uri(aiProperties.getAnalyzePath())
                // 由 RestClient 自动完成请求体的 JSON 序列化与响应的反序列化
                .body(request)
                .retrieve()
                .body(AiAnalyzeResponse.class);
    }

    @Override
    public GeneratedQuestionVO generate(AiGenerateRequest request) {
        log.debug("调用 AI 生成题目接口, path={}", aiProperties.getAnalyzePath());
        return aiRestClient.post()
                .uri(aiProperties.getGeneratePath())
                // 由 RestClient 自动完成请求体的 JSON 序列化与响应的反序列化
                .body(request)
                .retrieve()
                .body(GeneratedQuestionVO.class);
    }
}