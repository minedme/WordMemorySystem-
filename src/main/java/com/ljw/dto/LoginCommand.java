package com.ljw.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录入参。
 *
 * <p>登录失败时统一返回"用户名或密码错误"（40102），不区分"用户不存在"与"密码错误"，
 * 否则等于给攻击者一个账号枚举接口。</p>
 */
@Data
public class LoginCommand {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
