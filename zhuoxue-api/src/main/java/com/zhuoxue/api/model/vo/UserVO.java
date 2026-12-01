package com.zhuoxue.api.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 查询个人资料接口返回的数据。
 *
 * <p>为什么不直接返回 User 实体？因为 User 里有 passwordHash（密码哈希值）这种
 * 绝对不能返回给前端的敏感字段。返回一个只有安全字段的 Response 对象，可以避免密码泄露。</p>
 */
@Data
@Schema(description = "个人资料返回数据")
public class UserVO {

    /** 手机号（一般会做脱敏展示，例如 138****0000） */
    @Schema(description = "手机号，一般脱敏展示", example = "138****0000")
    private String phone;

    /** 昵称 */
    @Schema(description = "昵称")
    private String nickname;

    /** 头像地址 */
    @Schema(description = "头像访问地址")
    private String avatarUrl;

    /** 当前学段，为空表示用户尚未选择（短信自动注册的账号会出现这种情况） */
    @Schema(description = "当前学段：小学/初中/高中/大学/成人/职业，为空表示未选择", example = "初中")
    private String stage;
}
