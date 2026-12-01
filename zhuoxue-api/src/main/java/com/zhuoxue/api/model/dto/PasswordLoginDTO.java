package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 手机号密码登录接口（POST /api/auth/login）的专用请求参数。
 */
@Data
@Schema(description = "手机号密码登录请求参数")
public class PasswordLoginDTO {

    /** 手机号 */
    @Schema(description = "手机号", example = "13800000000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    /** 密码 */
    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}