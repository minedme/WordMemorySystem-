package com.ljw.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 装配。
 *
 * <p>Mapper 接口扫描必须在启动时完成，漏配会导致
 * {@code No MyBatis mapper was found} 警告，随后注入 Mapper 时抛
 * {@code NoSuchBeanDefinitionException}。SQL 与 resultMap 放在
 * {@code resources/mapper/**} 下，路径由 {@code mybatis.mapper-locations} 指定。</p>
 */
@Configuration
@MapperScan("com.ljw.mapper")
public class MyBatisConfig {
}
