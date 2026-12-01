package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 短信验证码登录接口（POST /api/auth/sms/login）的专用请求参数。
 */
@Data
@Schema(description = "短信验证码登录请求参数")
public class SmsLoginDTO {

    /** 手机号 */
    @Schema(description = "手机号", example = "13800000000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    /** 短信验证码 */
    @Schema(description = "短信验证码", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;
}