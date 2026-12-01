package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 修改个人资料接口（PUT /api/user/profile）的请求参数。
 *
 * <p>只允许用户修改昵称和头像地址，手机号、密码等敏感信息不放在这里，
 * 这样可以从源头上防止用户"越权"修改不该改的字段。</p>
 */
@Data
@Schema(description = "修改个人资料请求参数（只传要改的字段）")
public class UserDTO {

    /** 新昵称（不修改时可以传 null） */
    @Schema(description = "新昵称，不修改时不传")
    private String nickname;

    /** 新头像地址（必须先通过上传接口拿到，不修改时可以传 null） */
    @Schema(description = "新头像地址，需先调用上传头像接口获取")
    private String avatarUrl;

    /** 新学段（不修改时可以传 null） */
    @Schema(description = "当前学段：小学/初中/高中/大学/成人/职业，不修改时不传", example = "高中")
    private String stage;
}
