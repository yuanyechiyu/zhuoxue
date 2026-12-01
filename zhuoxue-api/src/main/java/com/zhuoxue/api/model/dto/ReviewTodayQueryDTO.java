package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 今日待复习错题查询接口（GET /api/wrong-questions/review/today）的请求参数。
 *
 * <p>用于分页拉取 next_review_time 已到期或从未安排复习的错题，只包含分页字段，
 * 筛选条件（仅本人数据、按到期时间升序）由后端固定处理。</p>
 */
@Data
@Schema(description = "今日待复习查询参数")
public class ReviewTodayQueryDTO {

    /** 页码，从 1 开始；不传或小于 1 时后端按 1 处理，默认 1 */
    @Schema(description = "页码，从 1 开始", example = "1")
    private Integer pageNum = 1;

    /** 每页条数；不传或小于 1 时后端按 10 处理，超过 50 时按 50 截断，默认 10 */
    @Schema(description = "每页条数", example = "10")
    private Integer pageSize = 10;
}
