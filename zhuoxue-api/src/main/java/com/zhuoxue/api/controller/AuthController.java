package com.zhuoxue.api.controller;

import com.zhuoxue.api.common.R;
import com.zhuoxue.api.model.dto.PasswordLoginDTO;
import com.zhuoxue.api.model.dto.RegisterDTO;
import com.zhuoxue.api.model.dto.SendSmsCodeDTO;
import com.zhuoxue.api.model.dto.SmsLoginDTO;
import com.zhuoxue.api.service.AuthService;
import com.zhuoxue.api.service.SmsCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证控制器：提供短信验证码、注册与登录接口。
 *
 * <p>路由前缀为 /api/auth，这些接口位于鉴权白名单中，无需登录即可访问；
 * 登录或注册成功后返回 JWT token，前端需在后续请求的 Authorization 请求头中携带。</p>
 */
@Tag(name = "认证", description = "短信验证码、注册与登录接口（无需登录）")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    /** 短信验证码服务 */
    private final SmsCodeService smsCodeService;

    /** 认证服务 */
    private final AuthService authService;

    /**
     * 发送短信验证码。
     *
     * <p>请求方式：POST /api/auth/sms/send，请求体 JSON 只需 {"phone": "13800000000"}</p>
     *
     * @param req 请求参数（这里只用到 phone）
     * @return 成功时 data 为 null
     */
    @Operation(summary = "发送短信验证码", description = "向指定手机号发送验证码，注册/登录/改密前使用")
    @PostMapping("/sms/send")
    public R<String> sendCode(@RequestBody SendSmsCodeDTO req) {
        // @RequestBody：把前端传来的 JSON 自动转换成 AuthRequest 对象
        smsCodeService.sendSmsCode(req.getPhone());
        return R.ok("短信验证码已发送！");
    }

    /**
     * 短信验证码登录。
     *
     * <p>请求方式：POST /api/auth/sms/login，请求体 {"phone": "...", "code": "123456"}</p>
     *
     * @param req 请求参数（phone + code）
     * @return 成功时 data 是 JWT token 字符串
     */
    @Operation(summary = "短信验证码登录", description = "校验手机号与验证码，成功返回 JWT token")
    @PostMapping("/sms/login")
    public R<String> smsLogin(@RequestBody SmsLoginDTO req) {
        return R.ok(authService.smsLogin(req.getPhone(), req.getCode()));
    }

    /**
     * 注册账号。
     *
     * <p>请求方式：POST /api/auth/register，请求体 {"phone": "...", "password": "...", "code": "...", "stage": "初中"}</p>
     *
     * @param req 请求参数（phone + password + code + stage）
     * @return 成功时 data 为 null
     */
    @Operation(summary = "注册账号", description = "手机号 + 密码 + 验证码 + 学段完成注册")
    @PostMapping("/register")
    public R<Void> register(@RequestBody RegisterDTO req) {
        authService.register(req.getPhone(), req.getPassword(), req.getCode(), req.getStage());
        return R.ok();
    }

    /**
     * 手机号 + 密码登录。
     *
     * <p>请求方式：POST /api/auth/login，请求体 {"phone": "...", "password": "..."}</p>
     *
     * @param req 请求参数（phone + password）
     * @return 成功时 data 是 JWT token 字符串
     */
    @Operation(summary = "手机号密码登录", description = "校验手机号与密码，成功返回 JWT token")
    @PostMapping("/login")
    public R<String> login(@RequestBody PasswordLoginDTO req) {
        String token = authService.login(req.getPhone(), req.getPassword());
        return R.ok(token);
    }

}
