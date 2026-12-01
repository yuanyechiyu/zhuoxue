package com.zhuoxue.api.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 错题实体类，对应数据库中的 wrong_question 表（错题本）。
 *
 * <p>本类是系统的核心业务数据：记录学生录入的每一道错题，包含题目原文、我的答案、
 * 正确答案、AI 分析结果，以及基于间隔重复算法维护的复习进度（掌握状态、复习档位、
 * 连续记住次数、下次复习时间等）。</p>
 *
 * <p>@Data 由 Lombok 自动生成 getter/setter/toString 等方法；
 * @TableName("wrong_question") 指定该类映射的数据表名。</p>
 */
@Data
@TableName("wrong_question")
public class WrongQuestion {

    /** 主键 ID。@TableId 标记主键字段，IdType.AUTO 表示由数据库自增生成，插入时无需手动赋值 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 错题所属用户的 ID，用于按用户隔离数据 */
    private Long userId;

    /** 关联的知识点节点 ID（对应 knowledge_nodes 表的叶子节点），用于按知识点归类与检索 */
    private Long knowledgeNodeId;

    /** 学段标识（冗余字段，避免联表查询），如 primary/junior/senior/university/adult */
    private String stage;

    /** 学科名称（冗余字段），如"数学""物理" */
    private String subject;

    /** 题型，如"解答题""选择题"，默认"解答题" */
    private String questionType;

    /** 题目难度，取值 1~5，数值越大越难 */
    private Integer difficulty;

    /** 题目内容（题干正文） */
    private String content;

    /** 学生作答的答案 */
    private String myAnswer;

    /** 题目的正确答案 */
    private String correctAnswer;

    /** 学生自己填写的错因描述 */
    private String errorReason;

    /** AI 生成的错因分析 */
    private String aiAnalysis;

    /** AI 生成的解题思路 */
    private String aiSolution;

    /** AI 分析任务状态：PENDING（待处理）/ PROCESSING（分析中）/ SUCCESS（成功）/ FAILED（失败） */
    private String aiStatus;

    /** 掌握状态：UNMASTERED（未掌握）/ VAGUE（似懂非懂）/ MASTERED（已掌握），由复习结果驱动更新 */
    private String masteryStatus;

    /** 间隔重复的复习档位，取值 0~5，分别对应 1/2/4/7/15/30 天的复习间隔 */
    private Integer reviewStage;

    /** 连续答对（记得）的次数，连续达到阈值后掌握状态会升级为 MASTERED */
    private Integer streak;

    /** 累计复习次数 */
    private Integer reviewCount;

    /** 累计复习答对（记得）次数 */
    private Integer correctCount;

    /** 累计复习答错（模糊或忘记）次数 */
    private Integer wrongCount;

    /** 下次应复习的时间，由间隔重复算法根据本次复习结果计算得出 */
    private LocalDateTime nextReviewTime;

    /** 上次复习的时间 */
    private LocalDateTime lastReviewTime;

    /** 记录创建时间 */
    private LocalDateTime createTime;

    /** 记录最后更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标记（@TableLogic）：0=未删除，1=已删除；MyBatis-Plus 查询时会自动过滤已删除记录 */
    @TableLogic
    private Integer deleted;
}
