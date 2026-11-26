package com.ljw.security;

import com.ljw.common.context.LoginUser;

import java.time.Instant;

/**
 * 解析后的令牌载荷。
 *
 * <p>除用户身份外额外带上 {@code jti} 与过期时间：
 * 登出时要用 jti 写黑名单，而黑名单的 TTL 必须等于"令牌剩余有效期"，
 * 多留一分钟都是安全隐患，少留一分钟则会误伤正常请求。</p>
 *
 * @param user     身份快照
 * @param jti      令牌唯一 ID
 * @param expiresAt 过期时间
 */
public record JwtPayload(LoginUser user, String jti, Instant expiresAt) {
}
