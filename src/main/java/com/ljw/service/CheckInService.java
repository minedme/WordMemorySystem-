package com.ljw.service;

import com.ljw.dto.CalendarQuery;
import com.ljw.vo.CheckInCalendarVO;
import com.ljw.vo.CheckInSummaryVO;

import java.util.List;

/**
 * 打卡服务：手动打卡、自动打卡、月历、汇总。
 *
 * <p>口径以 MySQL 为准（{@code check_in} 表），Redis 位图只是"这个月哪几天打过卡"的快速展示层，
 * 位图丢了不影响任何数字——这正是它敢设 400 天 TTL 的原因。</p>
 */
public interface CheckInService {

    /**
     * 手动打卡（幂等）。已打过卡也返回成功，只是 {@code alreadyChecked=true}。
     *
     * <p>统计值不是"加 1"，而是按当天流水重算——重复调用、自动打卡和手动打卡
     * 交叉调用，结果都一样，不会把 new_count 累加成 2 倍。</p>
     */
    CheckInSummaryVO checkIn();

    /**
     * 学习提交后自动打卡，失败只记日志、不抛异常。
     *
     * <p>由答题链路调用，因此必须"永不失败"：打卡失败不该让用户以为提交没成功。</p>
     */
    void autoCheckIn(Long userId);

    /** 月历，补全整月（未打卡的日期返回 {@code checked=false}） */
    List<CheckInCalendarVO> calendar(CalendarQuery query);

    /** 打卡汇总：连续天数、本月天数、总天数、今日是否已打卡 */
    CheckInSummaryVO summary();
}
