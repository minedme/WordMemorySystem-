package com.ljw.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 导入配置，绑定 {@code app.import.*}。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.import")
public class ImportProperties {

    /** 单批写入条数，太大容易触发锁等待与超大事务 */
    private int batchSize = 500;

    /** 导入进度在 Redis 中的保留小时数 */
    private int progressTtlHours = 24;

    /** 文件大小上限（MB），需与 spring.servlet.multipart.max-file-size 保持一致 */
    private int maxFileMb = 20;
}
