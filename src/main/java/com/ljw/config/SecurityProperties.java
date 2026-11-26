package com.ljw.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 安全配置，绑定 {@code app.security.*}。
 *
 * <p>白名单元素格式 {@code METHOD:/path/**}，由 SecurityConfig 解析后逐条放行；
 * 未命中任何一条且未携带有效令牌即 401。用 List 绑定而非逗号字符串，
 * 避免路径里出现逗号时被切断。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.security")
public class SecurityProperties {

    /** 免鉴权路径，形如 POST:/api/users */
    private List<String> permitUrls = new ArrayList<>();

    /**
     * 允许跨域的前端源（精确匹配，不支持 {@code *}——开了凭证就不能用通配符）。
     *
     * <p>本地开发默认放行 Vite 的 5173；生产若前后端同源（nginx 反代）可以留空，
     * 空白名单时 CorsConfigurationSource 不生效，行为与现在一致。</p>
     */
    private List<String> allowedOrigins = new ArrayList<>(List.of(
            "http://localhost:5173", "http://127.0.0.1:5173"));
}
