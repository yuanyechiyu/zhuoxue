package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 修改 AI 生成题目的请求参数。
 *
 * <p>「传了才改」：只有非 null 的字段会被更新，未传字段保持原值；
 * 至少要传一个字段，否则后端返回 400。</p>
 */
@Data
@Schema(description = "生成题目修改参数")
public class GeneratedQuestionUpdateDTO {

    /** 题型，可选 */
    @Schema(description = "题型")
    private String questionType;

    /** 难度 1-5，可选 */
    @Schema(description = "难度 1-5", example = "3")
    private Integer difficulty;

    /** 题干，可选；传了就不能是纯空白 */
    @Schema(description = "题目内容")
    private String content;

    /** 参考答案，可选 */
    @Schema(description = "参考答案")
    private String answer;

    /** 题目解析，可选 */
    @Schema(description = "题目解析")
    private String analysis;
}
