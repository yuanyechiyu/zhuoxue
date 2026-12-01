package com.zhuoxue.api.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 复习记录实体类，对应数据库中的 review_record 表。
 *
 * <p>每复习一次错题就写入一条记录，用于留存本次复习的反馈结果、复习前后的掌握状态、
 * 备注以及下次复习时间，便于后续统计复习轨迹与回看历史。</p>
 */
@Data
@TableName("review_record")  // 对应 review_record 表
public class ReviewRecord {

    @TableId(type = IdType.AUTO)
    private Long id;               // 主键

    private Long userId;           // 用户 ID
    private Long questionId;       // 复习的是哪道错题
    private String result;         // 复习结果：REMEMBER（记得）/ VAGUE（模糊）/ FORGET（忘记）
    private String masteryBefore;  // 复习前的掌握状态
    private String masteryAfter;   // 复习后的掌握状态
    private String remark;         // 复习时写的备注

    private LocalDateTime reviewTime;      // 复习发生的时间，新增时自动填充

    private LocalDateTime nextReviewTime;  // 这次复习算出的下次复习时间
}