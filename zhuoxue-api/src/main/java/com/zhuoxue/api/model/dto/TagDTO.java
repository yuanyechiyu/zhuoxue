package com.zhuoxue.api.model.dto;

import lombok.Data;

/**
 * 创建 / 修改标签接口（POST /api/tag、PUT /api/tag/{id}）的请求参数。
 *
 * <p>创建与修改共用该类：创建时由后端连同当前登录用户生成新标签，修改时标签 id 由路径参数传入。</p>
 */
@Data
public class TagDTO {

    /** 标签名称，创建与修改时都由后端校验不能为空；同一用户下标签名称不可重复 */
    private String name;

    /** 标签颜色，非必填、可空；未传时不设置颜色 */
    private String color;
}
