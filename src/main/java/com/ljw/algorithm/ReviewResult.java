package com.ljw.algorithm;

import com.ljw.common.enums.ProgressStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * SM-2 计算结果，纯值对象，不依赖 Spring。
 *
 * <p>{@code mastered} 与 {@code status == MASTERED} 等价，单独给一个布尔是给前端做
 * "刚刚掌握"的提示动画用——每次提交后前端只需要判断这个字段，不必自己比对枚举。</p>
 */
public record ReviewResult(
        BigDecimal easeFactor,
        int repetitions,
        int intervalDays,
        LocalDateTime nextReviewAt,
        ProgressStatus status,
        boolean mastered) {
}
