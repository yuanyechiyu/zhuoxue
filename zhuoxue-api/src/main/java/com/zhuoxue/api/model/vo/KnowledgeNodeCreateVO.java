package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 新增知识点节点接口（POST /api/knowledgeNode）的专用返回对象。
 *
 * <p>返回创建成功后的节点完整信息，前端据此把新节点挂到知识点树的正确位置。</p>
 */
@Data
@Schema(description = "新增知识点节点返回数据")
public class KnowledgeNodeCreateVO {

    /** 节点 id */
    @Schema(description = "节点 id")
    private Long id;

    /** 父节点 id，0 表示根节点 */
    @Schema(description = "父节点 id，0 表示根节点")
    private Long parentId;

    /** 学段标识，如 primary/junior/senior/university/adult */
    @Schema(description = "学段标识")
    private String stage;

    /** 学科名称 */
    @Schema(description = "学科名称")
    private String subject;

    /** 节点名称 */
    @Schema(description = "节点名称")
    private String name;

    /** 节点层级：1=学科，2=章/单元，3=知识点（叶子节点） */
    @Schema(description = "节点层级：1=学科，2=章/单元，3=知识点")
    private Integer level;

    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createdTime;
}