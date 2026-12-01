package com.zhuoxue.api.controller;

import com.zhuoxue.api.common.R;
import com.zhuoxue.api.model.dto.ChangePasswordDTO;
import com.zhuoxue.api.model.dto.UserDTO;
import com.zhuoxue.api.model.vo.UserVO;
import com.zhuoxue.api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户", description = "个人资料与密码相关接口（需登录）")
@SecurityRequirement(name = "Authorization")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    /** 用户服务 */
    private final UserService userService;

    /**
     * 查询当前登录用户的个人资料。
     *
     * <p>请求方式：GET /api/user/profile（无需请求体，用户身份从 token 中获取）</p>
     *
     * @return data 为手机号、昵称、头像
     */
    @Operation(summary = "查询个人资料", description = "根据 token 中的用户身份返回手机号、昵称、头像")
    @GetMapping("/profile")
    public R<UserVO> getProfile() {
        return R.ok(userService.getProfile());
    }

    /**
     * 修改当前登录用户的个人资料。
     *
     * <p>请求方式：PUT /api/user/profile，请求体 {"nickname": "...", "avatarUrl": "..."}，
     * 只想改其中一个字段时，另一个字段不传即可。</p>
     *
     * @param userDTO 要修改的内容
     * @return 操作结果
     */
    @Operation(summary = "修改个人资料", description = "只传要修改的字段，未传字段保持原值")
    @PutMapping("/profile")
    public R<String> putProfile(@RequestBody UserDTO userDTO) {
        userService.putProfile(userDTO);
        return R.ok("个人资料修改成功！");
    }

    /**
     * 给当前用户绑定的手机号发送验证码（改密码前使用）。
     *
     * <p>请求方式：POST /api/user/password/code，无需请求体</p>
     *
     * @return 操作结果
     */
    @Operation(summary = "发送改密验证码", description = "向当前用户绑定的手机号发送验证码")
    @PostMapping("/password/code")
    public R<String> sendPasswordCode() {
        userService.sendPasswordCode();
        return R.ok("验证码已发送！");
    }

    /**
     * 修改当前登录用户的密码。
     *
     * <p>请求方式：PUT /api/user/password，请求体
     * {"newPassword": "...", "phone": "...", "code": "..."}</p>
     *
     * @param req 新密码、手机号、验证码
     * @return 操作结果
     */
    @Operation(summary = "修改密码", description = "需再次校验手机号与短信验证码")
    @PutMapping("/password")
    public R<String> changePassword(@RequestBody ChangePasswordDTO req) {
        userService.changePassword(req);
        return R.ok("密码修改成功！");
    }
}
