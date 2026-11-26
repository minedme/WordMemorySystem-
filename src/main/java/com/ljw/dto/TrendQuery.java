package com.ljw.dto;

import lombok.Data;

/**
 * 趋势查询入参（{@code GET /api/statistics/trend}）。
 *
 * <p>{@code days} 在 Service 里校验（1–{@link com.ljw.common.constant.AppConstants#TREND_MAX_DAYS}），
 * 不用 {@code @Max} 写死：上限来自配置口径，统一在 Service 里判并返回具体提示。</p>
 */
@Data
public class TrendQuery {

    /** 最近多少天（含今天），null 默认 7 */
    private Integer days;
}
