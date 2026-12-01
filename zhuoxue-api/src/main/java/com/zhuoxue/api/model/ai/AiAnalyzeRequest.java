package com.zhuoxue.api.model.ai;

import lombok.Data;

import java.util.List;

/**
 * 调用 AI 分析接口的请求体。
 */
@Data
public class AiAnalyzeRequest {

    private Long userId;

    private String questionType;

    private String stage;

    private String subject;

    private String chapter;

    private String knowledgePoint;

    private String correctAnswer;

    private String errorReason;

    /** 题目内容（题干，通常是 OCR 识别出来的文字） */
    private String content;

    /** 学生的作答内容 */
    private String myAnswer;
}