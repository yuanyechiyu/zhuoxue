package com.zhuoxue.api.model.dto;

import lombok.Data;

@Data
public class KnowledgeNodeCreateDTO {
    private Long parentId;

    private String stage;

    private String subject;

    private String name;

    private Integer level;
}
