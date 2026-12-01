package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 修改错题的请求参数。
 *
 * <p>所有字段都可选，语义是"传了才改"：前端只传要改的字段，没传的字段保持原值
 * （MyBatis-Plus 更新时会自动忽略 null 字段）。</p>
 *
 * <p>这里保留了学科、难度、正确答案等字段，是为了让用户能纠正 AI 识别错误的结果；
 * 但故意不包含 masteryStatus、reviewStage、nextReviewTime 等复习字段，
 * 它们只能由复习算法更新，不能让用户随意改。</p>
 */
@Data
@Schema(description = "修改错题请求参数（传了才改，未传字段保持原值）")
public class WrongQuestionUpdateDTO {


    /** 题型 */
    @Schema(description = "题型", example = "解答题")
    private String questionType;

    /** 题目内容 */
    @Schema(description = "题目内容")
    private String content;

    /** 我的答案 */
    @Schema(description = "我的答案")
    private String myAnswer;

    /** 错误原因 */
    @Schema(description = "错误原因")
    private String errorReason;

}