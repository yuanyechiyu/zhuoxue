package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 错题列表项 VO。
 *
 * <p>为什么不复用 WrongQuestionDetailVO？因为列表接口一次要返回多条记录，
 * 而详情里的 aiAnalysis / aiSolution / correctAnswer / errorReason / myAnswer 都是 TEXT 大字段，
 * 列表页根本用不到，只会白白撑大响应体。单独定义列表 VO 可以只暴露列表需要的字段。</p>
 *
 * <p>前端点进某一条时，再调用详情接口 GET /api/wrong-questions/{id} 拿完整数据即可。</p>
 */
@Data
@Schema(description = "错题列表项")
public class WrongQuestionListVO {

    /** 错题 id */
    @Schema(description = "错题 id")
    private Long id;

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

    /** 题目内容（列表页一般只显示前几行，截断交给前端做） */
    @Schema(description = "题目内容，列表页展示时由前端截断")
    private String content;

    /** AI 分析状态：PENDING / PROCESSING / SUCCESS / FAILED */
    @Schema(description = "AI 分析状态：PENDING / PROCESSING / SUCCESS / FAILED")
    private String aiStatus;

    /** 掌握状态：UNMASTERED / VAGUE / MASTERED */
    @Schema(description = "掌握状态：UNMASTERED / VAGUE / MASTERED")
    private String masteryStatus;

    /** 间隔重复阶段（复习进行到第几档） */
    @Schema(description = "间隔重复阶段")
    private Integer reviewStage;

    /** 下次复习时间 */
    @Schema(description = "下次复习时间")
    private LocalDateTime nextReviewTime;

    /** 来源，例如"手动录入""拍照识别" */
    @Schema(description = "来源，例如手动录入、拍照识别")
    private String source;

    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
