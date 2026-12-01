package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 新增错题接口（POST /api/wrong-questions）的请求参数。
 *
 * <p>用户只需提供题目内容与可选的我的答案，知识点、学科、学段、题型、答案及 AI 分析结果
 * 均由后端调用 AI 服务自动补全。</p>
 */
@Data
@Schema(description = "新增错题请求参数")
public class WrongQuestionCreateDTO {

    /** 题型，如 选择题/填空题/解答题，默认"解答题" */
    @Schema(description = "题型", example = "解答题")
    private String questionType;

    /** 所属科目（可空；未传时若选择了知识点则取知识点的学科） */
    @Schema(description = "所属科目", example = "Python")
    private String subject;

    @Schema(description = "所属知识点", example = "for循环")
    private Long knowledgeNodeId;

    /** 关联标签 id 列表（可空；必须是当前学生自己的标签） */
    @Schema(description = "关联标签 id 列表")
    private List<Long> tagIds;

    /** 正确答案（可空） */
    @Schema(description = "正确答案")
    private String correctAnswer;

    /** 错因描述（可空） */
    @Schema(description = "错因描述")
    private String errorReason;

    /** 题目内容，必填 */
    @Schema(description = "题目内容", requiredMode = Schema.RequiredMode.REQUIRED, example = "求极限 lim(x->0) sinx/x")
    private String content;

    /** 我的答案（可空） */
    @Schema(description = "我的答案，可以不传")
    private String myAnswer;
}
