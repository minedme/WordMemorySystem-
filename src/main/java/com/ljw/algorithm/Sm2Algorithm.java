package com.ljw.algorithm;

import com.ljw.common.constant.AppConstants;
import com.ljw.common.enums.ProgressStatus;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.entity.UserWordProgress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * SM-2 间隔重复算法（纯函数，无 Spring 依赖，可直接单测）。
 *
 * <p>规则见开发设计文档 9.5.1：</p>
 * <ol>
 *   <li>{@code EF' = EF + (0.1 − (5−q) × (0.08 + (5−q) × 0.02))}，下限 1.30，保留 2 位；</li>
 *   <li>{@code q < 3} 视为遗忘：{@code repetitions = 0}、{@code interval = 1}；</li>
 *   <li>{@code q ≥ 3}：原 {@code repetitions} 为 0→1 天、1→6 天、≥2→{@code round(旧间隔 × EF')}；</li>
 *   <li>掌握：{@code interval ≥ 21 && repetitions ≥ 5}。</li>
 * </ol>
 *
 * <p><b>为什么用 BigDecimal</b>：EF 要参与"保留两位 + 参与下一次乘法"，用 double 会出现
 * 2.5999999 这类值，连续复习几十次后间隔就漂了。EF 全程 {@code HALF_UP} 到 2 位。</p>
 */
public final class Sm2Algorithm {

    private Sm2Algorithm() {
    }

    /**
     * 计算下一次复习参数。
     *
     * @param current 当前进度，首次学习传 null
     * @param quality 质量分 0-5，小于 3 视为遗忘
     * @param now     当前时间，用于算 nextReviewAt（不要在算法内部取 now，否则无法单测）
     */
    public static ReviewResult calculate(UserWordProgress current, int quality, LocalDateTime now) {
        if (quality < AppConstants.QUALITY_MIN || quality > AppConstants.QUALITY_MAX) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "质量分需在 " + AppConstants.QUALITY_MIN + "-" + AppConstants.QUALITY_MAX + " 之间");
        }
        if (now == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "计算时间不能为空");
        }

        BigDecimal easeFactor = current == null || current.getEaseFactor() == null
                ? AppConstants.INITIAL_EASE_FACTOR : current.getEaseFactor();
        int repetitions = current == null || current.getRepetitions() == null
                ? 0 : current.getRepetitions();
        int intervalDays = current == null || current.getIntervalDays() == null
                ? 0 : current.getIntervalDays();

        // 1. 更新难度因子
        easeFactor = nextEaseFactor(easeFactor, quality);

        // 2. 判定间隔与连续次数
        if (quality < AppConstants.QUALITY_PASS) {
            repetitions = 0;
            intervalDays = AppConstants.FIRST_INTERVAL_DAYS;
        } else {
            if (repetitions == 0) {
                intervalDays = AppConstants.FIRST_INTERVAL_DAYS;
            } else if (repetitions == 1) {
                intervalDays = AppConstants.SECOND_INTERVAL_DAYS;
            } else {
                intervalDays = BigDecimal.valueOf(intervalDays)
                        .multiply(easeFactor)
                        .setScale(0, RoundingMode.HALF_UP)
                        .intValue();
            }
            repetitions = repetitions + 1;
        }

        // 3. 溢出保护：100 年封顶，避免连续 q=5 把 LocalDateTime 撑爆
        intervalDays = Math.min(intervalDays, AppConstants.MAX_INTERVAL_DAYS);
        intervalDays = Math.max(intervalDays, AppConstants.FIRST_INTERVAL_DAYS);

        // 4. 状态判定
        boolean mastered = intervalDays >= AppConstants.MASTER_MIN_INTERVAL_DAYS
                && repetitions >= AppConstants.MASTER_MIN_REPETITIONS;
        ProgressStatus status = mastered
                ? ProgressStatus.MASTERED
                : (repetitions <= 1 ? ProgressStatus.LEARNING : ProgressStatus.REVIEW);

        return new ReviewResult(easeFactor, repetitions, intervalDays,
                now.plusDays(intervalDays), status, mastered);
    }

    /** {@code EF' = EF + (0.1 − (5−q) × (0.08 + (5−q) × 0.02))}，下限 1.30，两位小数 */
    static BigDecimal nextEaseFactor(BigDecimal easeFactor, int quality) {
        int diff = AppConstants.QUALITY_MAX - quality;
        BigDecimal delta = BigDecimal.valueOf(0.1)
                .subtract(BigDecimal.valueOf(diff)
                        .multiply(BigDecimal.valueOf(0.08)
                                .add(BigDecimal.valueOf(diff).multiply(BigDecimal.valueOf(0.02)))));
        BigDecimal next = easeFactor.add(delta).setScale(2, RoundingMode.HALF_UP);
        return next.compareTo(AppConstants.MIN_EASE_FACTOR) < 0
                ? AppConstants.MIN_EASE_FACTOR : next;
    }
}
