package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 登录结果出参。
 *
 * <p>一次性把令牌、有效期、用户信息返回，前端不必登录后再多发一次
 * {@code GET /api/users/me}，减少一次往返。</p>
 */
@Data
@Builder
public class LoginVO {

    /** JWT，前端存 localStorage 并在后续请求的 Authorization 头里携带 */
    private String token;

    /** 有效期（秒），前端据此提前刷新或提示重新登录 */
    private long expiresIn;

    /** 当前用户信息 */
    private UserVO user;
}
