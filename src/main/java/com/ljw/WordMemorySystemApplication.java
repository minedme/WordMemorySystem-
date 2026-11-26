package com.ljw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * 应用启动类。
 *
 * <p>{@code @ConfigurationPropertiesScan} 负责注册 {@code com.ljw.config} 下所有
 * {@code @ConfigurationProperties} 属性类（app.jwt.* / app.security.* 等），
 * 漏了会报 "No qualifying bean of type JwtProperties"。</p>
 *
 * <p>{@code exclude = UserDetailsServiceAutoConfiguration.class}：本系统的认证在
 * {@code AuthService} 里用 BCrypt 自行完成，不使用 Spring Security 的
 * {@code UserDetailsService}。不排除的话，启动日志会打印
 * "Using generated security password: xxx"，白白制造一个默认内存用户。</p>
 *
 * <p>Mapper 扫描统一放在 {@code com.ljw.config.MyBatisConfig}，
 * 不要在这里重复标注 {@code @MapperScan}——重复注册会触发 Bean 定义冲突。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class WordMemorySystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(WordMemorySystemApplication.class, args);
    }

}
