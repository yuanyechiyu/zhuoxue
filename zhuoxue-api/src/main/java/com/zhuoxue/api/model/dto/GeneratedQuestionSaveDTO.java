package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 保存 AI 生成题目的请求参数。
 *
 * <p>AI 生成接口只做预览、不入库；用户点击「保存」后，
 * 前端把预览内容原样提交到这里，才真正写入 generated_question 表。</p>
 */
@Data
@Schema(description = "保存生成题目参数")
public class GeneratedQuestionSaveDTO {

    /** 来源错题 id：后端用它反查知识点、学科、学段，并校验归属；按知识点出题时为空 */
    @Schema(description = "来源错题 id")
    private Long sourceQuestionId;

    /** 知识点 id：按知识点随机出题时使用，与 sourceQuestionId 二选一 */
    @Schema(description = "知识点 id")
    private Long knowledgeNodeId;

    @Schema(description = "题型")
    private String questionType;

    @Schema(description = "难度 1-5", example = "3")
    private Integer difficulty;

    @Schema(description = "题目内容")
    private String content;

    @Schema(description = "参考答案")
    private String answer;

    @Schema(description = "题目解析")
    private String analysis;

    @Schema(description = "AI 自校验结果：1 通过，0 未通过")
    private Integer verified;

    @Schema(description = "校验说明")
    private String verifyNote;
}