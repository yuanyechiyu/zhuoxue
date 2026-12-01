package com.zhuoxue.api.service;

import com.zhuoxue.api.model.ai.AiAnalyzeRequest;
import com.zhuoxue.api.model.ai.AiAnalyzeResponse;
import com.zhuoxue.api.model.ai.AiGenerateRequest;
import com.zhuoxue.api.model.entity.GeneratedQuestion;
import com.zhuoxue.api.model.vo.GeneratedQuestionVO;

/**
 * AI 分析服务。
 */
public interface AiService {

    /**
     * 调用外部 AI 服务分析一道错题。
     *
     * <p>把题目内容与我的答案提交给 AI 服务，由其判定学科、学段、知识点、
     * 题型、难度、正确答案、错误原因与解析等信息。</p>
     *
     * @param request AI 分析请求（题目内容与我的答案）
     * @return AI 分析结果
     */
    AiAnalyzeResponse analyze(AiAnalyzeRequest request);

    GeneratedQuestionVO generate(AiGenerateRequest request);
}