package com.zhuoxue.api.model.ai;

import lombok.Data;

@Data
public class AiGenerateRequest {
    private Long userId;

    /** 用户当前学段，用于约束 AI 不得跨学段生成内容 */
    private String stage;

    private String subject;

    private String chapter;

    private String knowledgePoint;

    private String questionType;

    private Integer difficulty;

    private String content;
}
