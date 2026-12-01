package com.zhuoxue.api.model.dto;

import lombok.Data;

/**
 * 修改知识点节点的入参。
 *
 * <p>只允许修改名称：父节点不允许变更，避免子树断裂；
 * 若修改的是一级学科节点，服务层会同步更新其下节点的 subject 冗余字段。</p>
 */
@Data
public class KnowledgeNodeUpdateDTO {

    private String name;
}
