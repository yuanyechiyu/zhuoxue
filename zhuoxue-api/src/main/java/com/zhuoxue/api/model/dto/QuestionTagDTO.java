package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 给错题打标签接口（POST /api/wrong-questions/{id}/tags）的请求参数。
 *
 * <p>错题 id 通过路径参数传入，请求体只需指定要绑定的标签 id。</p>
 */
@Data
@Schema(description = "错题打标签请求参数")
public class QuestionTagDTO {

    /** 标签 id，必填；必须是当前用户自己创建的标签 id */
    @Schema(description = "标签 id", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long tagId;
}
