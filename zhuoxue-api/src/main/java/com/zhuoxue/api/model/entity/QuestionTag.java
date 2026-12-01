package com.zhuoxue.api.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 错题-标签关联实体类，对应数据库中的 question_tag 关联表。
 *
 * <p>该表用于实现错题与标签之间的多对多关系：一行记录表示某道错题（questionId）
 * 被关联到某个标签（tagId）。</p>
 */
@Data
@TableName("question_tag")  // 对应 question_tag 关联表
public class QuestionTag {

    @TableId(type = IdType.AUTO)
    private Long id;          // 主键

    private Long questionId;  // 错题 ID
    private Long tagId;       // 标签 ID
}