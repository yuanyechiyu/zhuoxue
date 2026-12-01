package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发送短信验证码接口（POST /api/auth/sms/send）的专用请求参数。
 */
@Data
@Schema(description = "发送短信验证码请求参数")
public class SendSmsCodeDTO {

    /** 手机号 */
    @Schema(description = "手机号", example = "13800000000", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;
}