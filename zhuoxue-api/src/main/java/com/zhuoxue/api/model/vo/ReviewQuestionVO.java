package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 复习错题接口（POST /api/wrong-questions/{id}/review）的返回数据。
 *
 * <p>用于告知前端本次复习的反馈结果、掌握状态变化，以及按间隔重复算法算出的
 * 新档位和下次复习时间。</p>
 */
@Data
@Schema(description = "复习错题返回数据")
public class ReviewQuestionVO {

    /** 错题 id */
    @Schema(description = "错题 id")
    private Long questionId;

    /** 本次复习反馈：REMEMBER（记得）/ VAGUE（模糊）/ FORGET（忘记） */
    @Schema(description = "本次复习反馈：REMEMBER / VAGUE / FORGET")
    private String result;

    /** 复习前的掌握状态：UNMASTERED / VAGUE / MASTERED */
    @Schema(description = "复习前的掌握状态")
    private String masteryBefore;

    /** 复习后的掌握状态：UNMASTERED / VAGUE / MASTERED */
    @Schema(description = "复习后的掌握状态")
    private String masteryAfter;

    /** 新的间隔重复档位，数值越大表示下次复习间隔越长 */
    @Schema(description = "新的间隔重复档位")
    private Integer reviewStage;

    /** 连续记住次数；本次反馈非 REMEMBER 时会被重置为 0 */
    @Schema(description = "连续记住次数")
    private Integer streak;

    /** 累计复习次数（含本次） */
    @Schema(description = "累计复习次数")
    private Integer reviewCount;

    /** 本次距下次复习的天数，单位：天 */
    @Schema(description = "本次距下次复习的天数")
    private Integer intervalDays;

    /** 本次复习时间 */
    @Schema(description = "本次复习时间")
    private LocalDateTime lastReviewTime;

    /** 下次复习时间 = 本次复习时间 + intervalDays 天 */
    @Schema(description = "下次复习时间")
    private LocalDateTime nextReviewTime;
}
