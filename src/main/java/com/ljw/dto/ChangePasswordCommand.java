package com.ljw.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 修改密码入参。
 *
 * <p>必须校验原密码；成功后该用户<b>全部</b>历史令牌失效（token_version + 1），
 * 当前令牌同时进黑名单，前端收到 204 后应强制跳登录。</p>
 */
@Data
public class ChangePasswordCommand {

    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,32}$",
            message = "新密码需 6-32 位且同时包含字母和数字")
    private String newPassword;
}
