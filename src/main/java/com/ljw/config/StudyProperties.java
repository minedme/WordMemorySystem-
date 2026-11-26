package com.ljw.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 学习与会话配置，绑定 {@code app.study.*}。
 *
 * <p>限额的上下界同时受 {@code jakarta.validation} 注解与这里约束，取更严格者，
 * 避免前端绕过校验传一个超大值。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.study")
public class StudyProperties {

    /** 学习会话 Hash 的存活小时数 */
    private int sessionTtlHours = 2;

    /** 每日新词上限的最小值 */
    private int newLimitMin = 5;

    /** 每日新词上限的最大值 */
    private int newLimitMax = 100;

    /** 每日复习上限的最小值 */
    private int reviewLimitMin = 10;

    /** 每日复习上限的最大值 */
    private int reviewLimitMax = 500;

    /**
     * 随机学习每日上限。
     *
     * <p>随机学习是计划之外的加练，不占新词额度，但也不能无限制刷——
     * 每次答题都要写进度与流水，过高会把排行榜刷成"谁点得快"。</p>
     */
    private int randomLimitMax = 200;

    /** 随机学习每次默认抽多少个词（前端不传 limit 时的取值） */
    private int randomDefaultSize = 20;
}
