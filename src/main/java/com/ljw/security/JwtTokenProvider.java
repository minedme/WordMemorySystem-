package com.ljw.security;

import com.ljw.common.constant.SecurityConstants;
import com.ljw.common.context.LoginUser;
import com.ljw.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与解析（HS256）。
 *
 * <p>载荷：{@code sub}（用户 ID）、{@code username}、{@code role}、
 * {@code ver}（令牌版本）、{@code jti}、{@code iat} / {@code exp}。</p>
 *
 * <p>为什么同时要 {@code jti} 和 {@code ver}：</p>
 * <ul>
 *   <li>{@code jti} 解决"当前这一个令牌登出即失效"；</li>
 *   <li>{@code ver} 解决"禁用用户 / 改密码后，该用户所有历史令牌立即失效"——
 *       只靠黑名单无法枚举一个用户已签发的全部令牌。</li>
 * </ul>
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        // 密钥强度校验在启动期完成：解码后不足 32 字节会直接抛 WeakKeyException，
        // 宁可启动失败，也不要签发弱签名令牌
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.getSecret()));
    }

    /** 签发令牌 */
    public String create(LoginUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(properties.getExpireSeconds());
        return Jwts.builder()
                .subject(String.valueOf(user.getUserId()))
                .claim(SecurityConstants.CLAIM_USERNAME, user.getUsername())
                .claim(SecurityConstants.CLAIM_ROLE, user.getRole())
                .claim(SecurityConstants.CLAIM_TOKEN_VERSION, user.getTokenVersion())
                .claim(SecurityConstants.CLAIM_JTI, UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                // 显式指定 HS256：signWith(Key) 会按密钥长度自动挑 HS384/HS512，
                // 换密钥就等于换算法，属于隐式行为，必须钉死
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 解析并验签。
     *
     * @throws io.jsonwebtoken.JwtException 签名错误、过期、格式非法
     */
    public JwtPayload parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        LoginUser user = new LoginUser(
                Long.valueOf(claims.getSubject()),
                claims.get(SecurityConstants.CLAIM_USERNAME, String.class),
                claims.get(SecurityConstants.CLAIM_ROLE, String.class),
                claims.get(SecurityConstants.CLAIM_TOKEN_VERSION, Integer.class));

        return new JwtPayload(user,
                claims.get(SecurityConstants.CLAIM_JTI, String.class),
                claims.getExpiration().toInstant());
    }

    /** 令牌有效期（秒），用于黑名单 TTL */
    public long getExpireSeconds() {
        return properties.getExpireSeconds();
    }
}
