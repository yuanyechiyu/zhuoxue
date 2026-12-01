package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 注册接口（POST /api/auth/register）的专用请求参数。
 */
@Data
@Schema(description = "注册请求参数")
public class RegisterDTO {

    /** 手机号 */
    @Schema(description = "手机号", example = "13800000000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    /** 密码 */
    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    /** 短信验证码 */
    @Schema(description = "短信验证码", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /** 当前学段，注册时必填 */
    @Schema(description = "当前学段：小学/初中/高中/大学/成人/职业", example = "初中",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String stage;
}