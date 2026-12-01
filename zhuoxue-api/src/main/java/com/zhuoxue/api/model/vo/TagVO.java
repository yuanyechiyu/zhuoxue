package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 标签相关接口（创建、修改、详情、列表以及查询错题标签）的返回数据。
 *
 * <p>由标签实体转换而来，只暴露前端需要的字段。</p>
 */
@Data
@Schema(description = "标签返回数据")
public class TagVO {

    /** 标签 id */
    @Schema(description = "标签 id")
    private Long id;

    /** 标签名称 */
    @Schema(description = "标签名称")
    private String name;

    /** 标签颜色，未设置时可能为空 */
    @Schema(description = "标签颜色")
    private String color;

    /** 标签创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
