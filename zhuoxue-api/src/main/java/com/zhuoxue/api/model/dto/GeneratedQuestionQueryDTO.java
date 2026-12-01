package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AI 生成题目分页查询接口（GET /api/generate）的请求参数。
 *
 * <p>GET 请求，字段通过 URL 查询参数按名称绑定；所有筛选条件均可选，
 * 后端只会查询当前登录用户本人的生成题目。</p>
 */
@Data
@Schema(description = "生成题目分页查询参数")
public class GeneratedQuestionQueryDTO {

    /** 页码，从 1 开始；不传或小于 1 时后端按 1 处理 */
    @Schema(description = "页码，从 1 开始", example = "1")
    private Integer pageNum = 1;

    /** 每页条数；不传或小于 1 时后端按 10 处理，超过 50 时按 50 截断 */
    @Schema(description = "每页条数", example = "10")
    private Integer pageSize = 10;

    /** 学科名称，可选；传入时按学科精确匹配 */
    @Schema(description = "学科名称")
    private String subject;

    /** 题型，可选；传入时按题型精确匹配 */
    @Schema(description = "题型")
    private String questionType;

    /** 知识点节点 id，可选；传入时按知识点精确匹配 */
    @Schema(description = "知识点节点 id")
    private Long knowledgeNodeId;

    /** 关键词，可选；传入时按题目内容模糊匹配 */
    @Schema(description = "关键词，匹配题目内容")
    private String keyword;
}
