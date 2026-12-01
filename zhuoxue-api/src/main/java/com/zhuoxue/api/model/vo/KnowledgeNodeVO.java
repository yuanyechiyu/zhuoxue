package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识点节点通用返回对象。
 *
 * <p>用于三级逐级查询（学科 → 章节 → 知识点）以及管理页列表。
 * 额外返回 userId，前端据此判断是否为系统初始节点（userId=0，不可增删改）。</p>
 */
@Data
@Schema(description = "知识点节点返回数据")
public class KnowledgeNodeVO {

    @Schema(description = "节点 id")
    private Long id;

    @Schema(description = "父节点 id，0 表示根节点")
    private Long parentId;

    @Schema(description = "学段标识")
    private String stage;

    @Schema(description = "学科名称")
    private String subject;

    @Schema(description = "节点名称")
    private String name;

    @Schema(description = "节点层级：1=学科，2=章/单元，3=知识点")
    private Integer level;

    @Schema(description = "归属用户 id，0 表示系统初始节点")
    private Long userId;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "是否为系统初始节点（不可增删改）")
    public boolean isSystem() {
        return userId != null && userId == 0L;
    }
}
