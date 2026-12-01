package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 复习错题接口（POST /api/wrong-questions/{id}/review）的请求参数。
 *
 * <p>前端提交本次复习的反馈，后端据此按间隔重复算法更新掌握状态、复习档位与下次复习时间。</p>
 */
@Data
@Schema(description = "复习错题请求参数")
public class ReviewQuestionDTO {

    /** 复习反馈，必填；仅支持 REMEMBER（记得）、VAGUE（模糊）、FORGET（忘记），传其他值会被拒绝 */
    @Schema(description = "复习反馈：REMEMBER 记得 / VAGUE 模糊 / FORGET 忘记",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "REMEMBER")
    private String result;

    /** 复习备注，非必填、可空；仅用于记录本次复习的补充说明 */
    @Schema(description = "复习备注，可不传", example = "进位加法已经没问题了")
    private String remark;
}
