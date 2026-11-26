package com.ljw.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 保持率查询入参（{@code GET /api/statistics/retention}）。
 *
 * <p>{@code from}/{@code to} 按 {@code last_review_at} 过滤，都为 null 表示全周期。
 * 用 {@code LocalDate} 而不是时间戳：用户脑子里想的是"最近 30 天"，不是毫秒。</p>
 */
@Data
public class RetentionQuery {

    /** 起始日期（含），null 不限 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    /** 结束日期（含），null 不限 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;
}
