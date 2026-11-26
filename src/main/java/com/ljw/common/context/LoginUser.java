package com.ljw.common.context;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 当前登录用户的只读快照。
 *
 * <p>由 JWT 载荷解析而来，只承载鉴权判断需要的四项；业务字段一律不放在这里
 * （需要昵称、头像时按 userId 查库或缓存，避免上下文里出现过期数据）。</p>
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {

    /** 用户 ID */
    private Long userId;

    /** 用户名，仅用于日志排查 */
    private String username;

    /** 角色：USER / ADMIN */
    private String role;

    /** 令牌版本号，与 sys_user.token_version 比对以支持"全部令牌失效" */
    private Integer tokenVersion;
}
