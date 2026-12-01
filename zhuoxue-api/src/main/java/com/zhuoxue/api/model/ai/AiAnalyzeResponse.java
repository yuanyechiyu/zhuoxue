package com.zhuoxue.api.model.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * AI 分析接口的返回体。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiAnalyzeResponse {

    /** 学段（例如小学、初中、高中） */
    private String stage;

    /** 学科（例如数学、语文、英语） */
    private String subject;

    /** 所属章节 */
    private String chapter;

    /** 知识点名称 */
    private String knowledgePoint;

    /** 题型（例如选择题、填空题、解答题） */
    private String questionType;

    /** 难度等级（数值由 AI 服务定义） */
    private Integer difficulty;

    /** 正确答案 */
    private String correctAnswer;

    /** 错误原因分析 */
    private String errorReason;

    /** AI 给出的题目解析 */
    private String aiAnalysis;

    /** AI 给出的解题过程 */
    private String aiSolution;
}