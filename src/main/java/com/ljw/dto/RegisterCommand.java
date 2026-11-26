package com.ljw.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册入参。
 *
 * <p>【强制】DTO 里不出现 {@code userId}、{@code role}、{@code status}——
 * 这些由服务端决定，前端传了就丢弃，避免"注册即管理员"这类越权。</p>
 */
@Data
public class RegisterCommand {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名需为 4-20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,32}$",
            message = "密码需 6-32 位且同时包含字母和数字")
    private String password;

    @Size(max = 50, message = "昵称不能超过 50 个字符")
    private String nickname;
}
