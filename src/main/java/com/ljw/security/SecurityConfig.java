package com.ljw.security;

import com.ljw.config.SecurityProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 安全过滤链。
 *
 * <p>无状态（STATELESS）+ JWT 过滤器 + 方法级鉴权。
 * 白名单来自 {@code app.security.permit-urls}，格式 {@code METHOD:/path/**}，
 * <b>禁止</b>在代码里硬编码路径——加接口时改配置即可。</p>
 *
 * <p>关闭 csrf：前后端分离、无 Cookie 会话，CSRF 攻击面不存在；
 * 关闭 formLogin / httpBasic：避免 Spring 生成默认密码与 Basic 认证弹窗
 * （这也是启动日志里 {@code Using generated security password} 的来源）。</p>
 */
@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final SecurityProperties securityProperties;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(registry -> {
                    // 预检请求不携带令牌，必须放行：拦成 401 时浏览器只会报"CORS 失败"，
                    // 真实原因（鉴权）根本看不到，排查成本极高
                    registry.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    for (String rule : securityProperties.getPermitUrls()) {
                        registerPermitRule(registry, rule);
                    }
                    registry.anyRequest().authenticated();
                })
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** 注册一条白名单，格式非法时只告警不阻断启动（避免配置笔误导致服务起不来） */
    private void registerPermitRule(
            org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer<HttpSecurity>
                    .AuthorizationManagerRequestMatcherRegistry registry,
            String rule) {
        String[] parts = rule.split(":", 2);
        if (parts.length != 2) {
            log.warn("白名单配置格式非法，已忽略: {}", rule);
            return;
        }
        try {
            registry.requestMatchers(HttpMethod.valueOf(parts[0].trim()), parts[1].trim()).permitAll();
        } catch (IllegalArgumentException ex) {
            log.warn("白名单配置格式非法，已忽略: {}", rule);
        }
    }

    /** 密码编码器：BCrypt，cost 默认 10 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 跨域配置：只放行 {@code app.security.allowed-origins} 里的源。
     *
     * <p>用精确源而不是 {@code *}：本系统靠 Bearer 令牌而不是 Cookie，
     * 不开放凭证，但仍不给通配符——以后万一加 Cookie 认证，通配符会直接失效且难排查。</p>
     *
     * <p>只暴露 {@code Location} 一个响应头：创建类接口（201）前端要靠它拿新资源地址，
     * 其余响应头没必要给。</p>
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = securityProperties.getAllowedOrigins();
        configuration.setAllowedOrigins(origins == null ? List.of() : origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Location"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
