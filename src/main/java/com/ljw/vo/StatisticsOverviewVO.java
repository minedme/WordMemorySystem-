package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 学习总览（{@code GET /api/statistics/overview}）。
 *
 * <p>六个计数由<b>一条</b>聚合 SQL 算出（{@code user_word_progress} 走 {@code uk_user_word}），
 * {@code accuracy} 在 Service 里算并保留 1 位小数——SQL 里除零要写 {@code NULLIF} 再兜底，
 * 不如把"分母为 0 返回 0"这条规则放在 Java 里显式表达。</p>
 *
 * <p><b>必须保留无参构造</b>：MyBatis 直接映射这个 VO，缓存反序列化也依赖它。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsOverviewVO {

    /** 已学（{@code status != NEW}）：含已掌握 */
    private Integer learned;

    /** 已掌握（SM-2 判定 MASTERED） */
    private Integer mastered;

    /** 学习中（LEARNING + REVIEW） */
    private Integer learning;

    /** 此刻已到期待复习 */
    private Integer dueToday;

    /** 累计答题次数 = 答对 + 答错 */
    private Integer totalAnswers;

    /** 累计答对次数 */
    private Integer correctAnswers;

    /** 正确率百分比，保留 1 位小数；从未答题时为 0 */
    private BigDecimal accuracy;
}
