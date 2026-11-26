package com.ljw.common.constant;

/**
 * 鉴权相关常量：JWT 载荷字段名、请求头名、Bearer 前缀默认值。
 *
 * <p>载荷字段与 {@code com.ljw.security.JwtTokenProvider} 严格对应，
 * 改动必须同步过滤器的解析逻辑。</p>
 */
public final class SecurityConstants {

    private SecurityConstants() {
    }

    /** 载荷：用户 ID（同时作为 JWT 的 sub） */
    public static final String CLAIM_USER_ID = "sub";
    /** 载荷：用户名，仅用于日志排查，不参与鉴权判断 */
    public static final String CLAIM_USERNAME = "username";
    /** 载荷：角色 USER / ADMIN */
    public static final String CLAIM_ROLE = "role";
    /** 载荷：用户令牌版本号，与 sys_user.token_version 比对 */
    public static final String CLAIM_TOKEN_VERSION = "ver";
    /** 载荷：令牌唯一 ID，用于单令牌登出 */
    public static final String CLAIM_JTI = "jti";

    /** 默认请求头名（可被 app.jwt.header 覆盖） */
    public static final String DEFAULT_HEADER = "Authorization";
    /** 默认令牌前缀（含尾空格，可被 app.jwt.prefix 覆盖） */
    public static final String DEFAULT_PREFIX = "Bearer ";

    /** Spring Security 角色前缀 */
    public static final String ROLE_PREFIX = "ROLE_";
}
