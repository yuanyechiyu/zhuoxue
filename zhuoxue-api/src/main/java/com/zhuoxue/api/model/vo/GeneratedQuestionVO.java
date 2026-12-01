package com.zhuoxue.api.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class GeneratedQuestionVO {

    /** 生成题目记录 id */
    private Long id;

    private Long sourceQuestionId;

    private Long knowledgeNodeId;          // 关联 knowledge_nodes 叶子节点

    /** 知识点名称（由 knowledgeNodeId 关联查询得到） */
    private String knowledgeNodeName;

    private String subject;                // 冗余：学科名称

    private String stage;                  // 冗余：学段标识

    /** 题型，如"解答题""选择题" */
    private String questionType;

    /** 题目难度，取值 1~5，数值越大越难 */
    private Integer difficulty;

    /** AI 生成的题目内容（题干正文） */
    private String content;

    /** AI 生成的参考答案 */
    private String answer;

    /** AI 生成的题目解析 */
    private String analysis;

    private Integer verified;              // 1 通过，0 未通过

    /** 校验说明：记录 AI 自校验过程或未通过的原因 */
    private String verifyNote;

    /** 生成时间 */
    private LocalDateTime createTime;
}
