package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 新增错题接口（POST /api/wrong-questions）的专用返回对象。
 *
 * <p>与详情接口分开定义，避免后续两个接口的返回字段需求变化时相互影响。</p>
 */
@Data
@Schema(description = "新增错题返回数据")
public class WrongQuestionCreateVO {

    /** 错题 id */
    @Schema(description = "错题 id")
    private Long id;

    /** 所属用户 id */
    @Schema(description = "所属用户 id")
    private Long userId;

    /** 知识点节点 id */
    @Schema(description = "知识点节点 id")
    private Long knowledgeNodeId;

    /** 学科名称（冗余自知识点节点） */
    @Schema(description = "学科名称")
    private String subject;

    /** 学段标识（冗余自知识点节点） */
    @Schema(description = "学段标识")
    private String stage;

    /** 题型，数据库默认"解答题" */
    @Schema(description = "题型", example = "解答题")
    private String questionType;

    /** 难度 1-5，数据库默认 3 */
    @Schema(description = "难度 1-5", example = "3")
    private Integer difficulty;

    /** 题目内容 */
    @Schema(description = "题目内容")
    private String content;

    /** 我的答案 */
    @Schema(description = "我的答案")
    private String myAnswer;

    /** 正确答案（AI 回填） */
    @Schema(description = "正确答案，AI 回填")
    private String correctAnswer;

    /** 错误原因（AI 回填） */
    @Schema(description = "错误原因，AI 回填")
    private String errorReason;

    /** AI 错因分析（AI 回填） */
    @Schema(description = "AI 错因分析")
    private String aiAnalysis;

    /** AI 解题思路（AI 回填） */
    @Schema(description = "AI 解题思路")
    private String aiSolution;

    /** AI 分析状态：PENDING / PROCESSING / SUCCESS / FAILED */
    @Schema(description = "AI 分析状态：PENDING / PROCESSING / SUCCESS / FAILED")
    private String aiStatus;

    /** 掌握状态：UNMASTERED / VAGUE / MASTERED */
    @Schema(description = "掌握状态：UNMASTERED / VAGUE / MASTERED")
    private String masteryStatus;

    /** 间隔重复阶段（复习进行到第几档） */
    @Schema(description = "间隔重复阶段")
    private Integer reviewStage;

    /** 连续记住次数 */
    @Schema(description = "连续记住次数")
    private Integer streak;

    /** 累计复习次数 */
    @Schema(description = "累计复习次数")
    private Integer reviewCount;

    /** 累计答对次数 */
    @Schema(description = "累计答对次数")
    private Integer correctCount;

    /** 累计答错次数 */
    @Schema(description = "累计答错次数")
    private Integer wrongCount;

    /** 下次复习时间 */
    @Schema(description = "下次复习时间")
    private LocalDateTime nextReviewTime;

    /** 上次复习时间 */
    @Schema(description = "上次复习时间")
    private LocalDateTime lastReviewTime;

    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}