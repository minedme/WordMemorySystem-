package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 打卡汇总（{@code GET /api/check-ins/summary}，打卡接口也返回本结构）。
 *
 * <p>{@code currentStreak} 与 {@code todayChecked} 是<b>两个独立概念</b>：
 * 今天还没打卡时，连续天数从昨天往前算——否则用户一睁眼打开 App 就看到"连续 0 天"，
 * 会以为记录丢了。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckInSummaryVO {

    /** 本次打卡是否"本来就已经打过"（幂等命中），查询接口恒为 false */
    private Boolean alreadyChecked;

    /** 今天是否已打卡 */
    private Boolean todayChecked;

    /** 今天日期（服务端时区），yyyy-MM-dd */
    private LocalDate today;

    /** 连续打卡天数：今天未打卡则从昨天向前回溯 */
    private Integer currentStreak;

    /** 本月打卡天数 */
    private Integer monthDays;

    /** 累计打卡天数 */
    private Integer totalDays;
}
