package com.zhuoxue.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 修改密码接口（PUT /api/user/password）的请求参数。
 *
 * <p>修改密码为什么要带手机号和验证码？因为仅凭登录状态就允许改密码风险较高，
 * 要求再验证一次手机号 + 短信验证码，可以确认确实是本人在操作。</p>
 */
@Data
@Schema(description = "修改密码请求参数")
public class ChangePasswordDTO {

    /** 新密码 */
    @Schema(description = "新密码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;

    /** 当前账号绑定的手机号 */
    @Schema(description = "当前账号绑定的手机号", example = "13800000000")
    private String phone;

    /** 短信验证码 */
    @Schema(description = "短信验证码", example = "123456")
    private String code;
}
