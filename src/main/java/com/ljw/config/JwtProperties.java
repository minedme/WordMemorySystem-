package com.ljw.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置，绑定 {@code app.jwt.*}。
 *
 * <p>{@code secret} 必须是 Base64 编码、解码后 ≥ 32 字节的密钥，
 * 生产环境通过环境变量 {@code JWT_SECRET} 注入，<b>禁止</b>写进 yml 或代码。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** Base64 密钥，生产由 JWT_SECRET 覆盖 */
    private String secret;

    /** 有效期（秒），默认 7 天 */
    private long expireSeconds = 604800L;

    /** 请求头名 */
    private String header = "Authorization";

    /** 令牌前缀，注意尾部空格 */
    private String prefix = "Bearer ";
}
