package com.ljw.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 登录防护配置，绑定 {@code app.login.*}。
 *
 * <p>失败计数存 Redis，窗口期内达到阈值即锁定；锁定期间即使密码正确也拒绝，
 * 否则爆破防护形同虚设。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.login")
public class LoginProperties {

    /** 失败次数阈值 */
    private int failThreshold = 5;

    /** 锁定窗口（分钟），同时也是计数 Key 的 TTL */
    private int lockMinutes = 10;
}
