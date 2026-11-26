package com.ljw.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 分页配置，绑定 {@code app.page.*}。
 *
 * <p>超过 {@code maxSize} 直接返回 400，不做静默截断——静默截断会让调用方
 * 以为拿到了全量数据，比报错更难排查。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.page")
public class PageProperties {

    /** 默认每页条数 */
    private int defaultSize = 10;

    /** 每页最大条数 */
    private int maxSize = 100;
}
