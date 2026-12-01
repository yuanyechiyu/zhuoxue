package com.zhuoxue.api.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * AI 生成变式题实体类，对应数据库中的 generated_question 表。
 *
 * <p>当学生针对某道错题选择"举一反三"时，系统会调用 AI 生成同类型的变式题，
 * 生成结果（题干、答案、解析、AI 自校验结果、工作流执行轨迹）即保存为本类对象，
 * 并与来源错题及关联知识点建立对应关系。</p>
 */
@Data
@TableName("generated_question")
public class GeneratedQuestion {

    /** 主键 ID。@TableId 标记主键字段，IdType.AUTO 表示由数据库自增生成 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 生成题目所属用户的 ID，用于按用户隔离数据 */
    private Long userId;

    /** 来源错题 ID：本题由哪道错题通过"举一反三"生成，可为空 */
    private Long sourceQuestionId;

    private Long knowledgeNodeId;          // 关联 knowledge_nodes 叶子节点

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

    /** 生成记录的创建时间 */
    private LocalDateTime createTime;
}