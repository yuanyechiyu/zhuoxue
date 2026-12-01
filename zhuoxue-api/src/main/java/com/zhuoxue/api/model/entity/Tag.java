package com.zhuoxue.api.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 标签实体类，对应数据库中的 tag 表。
 *
 * <p>标签由用户自行创建，用于给错题做个性化归类（如"易错""重点"）。
 * 标签与错题之间是多对多关系，通过 question_tag 关联表建立联系。</p>
 */
@Data
@TableName("tag")  // 对应 tag 表
public class Tag {

    @TableId(type = IdType.AUTO)
    private Long id;          // 主键

    private Long userId;      // 标签的属主：哪个用户创建的
    private String name;      // 标签名，如「易错」
    private String color;     // 标签颜色

    private LocalDateTime createTime;  // 创建时间
}