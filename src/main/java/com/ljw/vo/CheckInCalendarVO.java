package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 打卡月历的一天（{@code GET /api/check-ins?month=yyyy-MM}）。
 *
 * <p><b>补全整月</b>：没有打卡的日期也会返回 {@code checked=false} 的一条，
 * 前端可以直接按数组下标渲染日历，不必自己做"日期 → 记录"的映射和缺省处理。</p>
 *
 * <p><b>必须保留无参构造</b>：MyBatis 直接映射这个 VO。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckInCalendarVO {

    /** 日期，yyyy-MM-dd */
    private String date;

    /** 当天是否打卡 */
    private Boolean checked;

    /** 当天新学单词数 */
    private Integer newCount;

    /** 当天复习单词数 */
    private Integer reviewCount;

    /** 当天学习时长（秒） */
    private Integer durationSeconds;
}
