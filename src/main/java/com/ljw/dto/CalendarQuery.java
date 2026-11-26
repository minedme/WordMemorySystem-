package com.ljw.dto;

import lombok.Data;

/**
 * 打卡日历查询入参（{@code GET /api/check-ins}）。
 *
 * <p>{@code month} 形如 {@code 2026-11}，缺省取当月。格式非法直接 400，
 * 不做"猜一个日期"的容错——静默返回别的月份比报错更难排查。</p>
 */
@Data
public class CalendarQuery {

    /** 月份 yyyy-MM，null/空 表示当月 */
    private String month;
}
