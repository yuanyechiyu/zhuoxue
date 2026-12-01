package com.zhuoxue.api.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 知识点节点实体类，对应数据库中的 knowledge_nodes 表。
 *
 * <p>用于组织"学段 → 学科 → 章/单元 → 知识点"的树形结构：每个节点通过 parentId
 * 指向父节点，parentId 为 0 表示根节点，level 表示节点所处层级。错题与 AI 变式题
 * 都会关联到叶子节点（具体知识点）上，以便按知识点归类与统计。</p>
 */
@Data
@TableName("knowledge_nodes")
public class KnowledgeNode {

    /** 主键 ID。@TableId 标记主键字段，IdType.AUTO 表示由数据库自增生成 */
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 父节点 ID，0 表示根节点；通过该字段构建知识点的树形层级 */
    private Long parentId = 0L;

    /** 学段标识，如 primary（小学）/junior（初中）/senior（高中）/university（大学）/adult（成人） */
    private String stage;

    /** 学科名称，如"数学""物理" */
    private String subject;

    /** 节点名称，如"极限的定义" */
    private String name;

    /** 节点层级：1=学科，2=章/单元，3=知识点（叶子节点） */
    private Integer level;

    /** 节点创建时间 */
    private LocalDateTime createdTime;
}