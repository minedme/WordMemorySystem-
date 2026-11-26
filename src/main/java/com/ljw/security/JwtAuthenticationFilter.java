package com.ljw.security;

import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.LoginUser;
import com.ljw.common.context.UserContext;
import com.ljw.config.JwtProperties;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器。
 *
 * <p>流程：取 Authorization 头 → 解析验签 → 校验 jti 黑名单 → 校验令牌版本
 * → 写入 SecurityContext 与 {@link UserContext}。</p>
 *
 * <p>解析失败<b>不在此处抛错</b>，只放行成匿名请求，由 SecurityConfig 的授权规则决定
 * 是否 401——这样"未登录"和"令牌过期"能统一走 {@code RestAuthenticationEntryPoint}，
 * 保证 401 响应体格式与其它接口一致。</p>
 *
 * <p>【强制】finally 中清理 {@link UserContext}：Tomcat 复用线程，
 * 不清会把上一个请求的用户带到下一个请求。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** 角色前缀，避免依赖枚举解析（解析失败会在过滤器里抛业务异常，位置很尴尬） */
    private static final String ROLE_PREFIX = "ROLE_";

    private final JwtTokenProvider tokenProvider;
    private final TokenVersionCache tokenVersionCache;
    private final StringRedisTemplate redisTemplate;
    private final JwtProperties jwtProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String token = resolveToken(request);
            if (token != null) {
                authenticate(token, request);
            }
            filterChain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }

    private void authenticate(String token, HttpServletRequest request) {
        JwtPayload payload;
        try {
            payload = tokenProvider.parse(token);
        } catch (JwtException | IllegalArgumentException ex) {
            // 过期、签名错误、格式非法：统一按匿名处理
            log.debug("令牌解析失败: {}", ex.getMessage());
            return;
        }

        if (isBlacklisted(payload.jti())) {
            log.debug("令牌已登出: jti={}", payload.jti());
            return;
        }

        LoginUser user = payload.user();
        if (!tokenVersionCache.matches(user.getUserId(), user.getTokenVersion())) {
            log.debug("令牌版本已失效: userId={}", user.getUserId());
            return;
        }

        List<SimpleGrantedAuthority> authorities =
                List.of(new SimpleGrantedAuthority(ROLE_PREFIX + user.getRole()));
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(user, null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserContext.set(user);
    }

    /**
     * 黑名单校验。
     *
     * <p>Redis 不可用时<b>降级放行</b>并告警：本系统的 Redis 是加速层，
     * 不能因为缓存故障导致全站 401。生产环境应配合监控告警。</p>
     */
    private boolean isBlacklisted(String jti) {
        if (jti == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(RedisKeys.authBlacklist(jti)));
        } catch (RuntimeException ex) {
            log.warn("Redis 不可用，跳过令牌黑名单校验: {}", ex.getMessage());
            return false;
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(jwtProperties.getHeader());
        if (header == null) {
            return null;
        }
        String prefix = jwtProperties.getPrefix();
        if (!header.startsWith(prefix)) {
            return null;
        }
        String token = header.substring(prefix.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
