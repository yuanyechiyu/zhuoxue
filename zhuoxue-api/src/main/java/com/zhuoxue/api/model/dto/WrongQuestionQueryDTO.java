package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 错题分页查询接口（GET /api/wrong-questions）的请求参数。
 *
 * <p>GET 请求，字段通过 URL 查询参数按名称绑定，不需要请求体；
 * 所有筛选条件均为可选，后端只会查询当前登录用户本人的错题。</p>
 */
@Data
@Schema(description = "错题分页查询参数")
public class WrongQuestionQueryDTO {

    /** 页码，从 1 开始；不传或小于 1 时后端按 1 处理，默认 1 */
    @Schema(description = "页码，从 1 开始", example = "1")
    private Integer pageNum = 1;

    /** 每页条数；不传或小于 1 时后端按 10 处理，超过 50 时按 50 截断，默认 10 */
    @Schema(description = "每页条数", example = "10")
    private Integer pageSize = 10;

    /** 学科名称，可选；传入时按学科精确匹配 */
    @Schema(description = "学科名称")
    private String subject;

    /** 学段标识，可选；传入时按学段精确匹配 */
    @Schema(description = "学段标识")
    private String stage;

    /** 知识点节点 id，可选；传入时按知识点精确匹配 */
    @Schema(description = "知识点节点 id")
    private Long knowledgeNodeId;

    /** 掌握状态，可选；枚举值 UNMASTERED（未掌握）/ VAGUE（模糊）/ MASTERED（已掌握） */
    @Schema(description = "掌握状态：UNMASTERED / VAGUE / MASTERED")
    private String masteryStatus;

    /** 题型，可选；传入时按题型精确匹配 */
    @Schema(description = "题型")
    private String questionType;

    /** 关键词，可选；传入时按题目内容模糊匹配 */
    @Schema(description = "关键词，匹配题目内容")
    private String keyword;

    /** 章节名称，可选；需配合 subject/stage 使用，按同名章节下所有知识点过滤 */
    @Schema(description = "章节名称")
    private String chapter;

    /** 知识点名称，可选；需配合 subject/stage 使用，按同名知识点过滤 */
    @Schema(description = "知识点名称")
    private String knowledgePoint;

    /** 难度，可选；传入时按难度精确匹配（1~5） */
    @Schema(description = "难度 1~5")
    private Integer difficulty;

    /** 录入时间区间起点，可选，格式 yyyy-MM-dd HH:mm:ss */
    @Schema(description = "录入时间起")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /** 录入时间区间终点，可选，格式 yyyy-MM-dd HH:mm:ss */
    @Schema(description = "录入时间止")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /** 排序字段，可选；仅支持 updateTime（按更新时间倒序）、nextReviewTime（按下次复习时间升序），其他值一律按 createTime 倒序 */
    @Schema(description = "排序字段，仅支持白名单内的字段")
    private String orderBy;
}
