package com.ljw.service.impl;

import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.dto.CalendarQuery;
import com.ljw.mapper.CheckInMapper;
import com.ljw.service.CheckInService;
import com.ljw.vo.CheckInCalendarVO;
import com.ljw.vo.CheckInSummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 打卡实现。
 *
 * <p>日统计用"按流水重算"而不是"计数 +1"：自动打卡、手动打卡、重复点击可能同时发生，
 * 累加式写法很容易把 new_count 加成 2 倍；重算式写法无论调用几次结果都一样。</p>
 *
 * <p>连续天数在 Java 里回溯而不是用 SQL 递归：单用户最多几千条打卡记录，
 * 全取出来用 {@link HashSet} 判断比递归 CTE 更可靠，跨月跨年不需要特殊处理。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckInServiceImpl implements CheckInService {

    /** 位图 TTL：400 天，跨年后上一年还能看一年 */
    private static final Duration BITMAP_TTL = Duration.ofDays(400);

    /** 回溯连续天数时最多取多少条打卡记录（连打 10 年才会碰到上限） */
    private static final int STREAK_LOOKBACK_LIMIT = 1000;

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter BITMAP_MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    private final CheckInMapper checkInMapper;
    private final StringRedisTemplate redisTemplate;

    @Override
    public CheckInSummaryVO checkIn() {
        Long userId = UserContext.requireUserId();
        LocalDate today = LocalDate.now();
        boolean alreadyChecked = checkInMapper.countByUserAndDate(userId, today) > 0;

        checkInMapper.upsertTodayStats(userId, today);
        markBitmap(userId, today);

        log.info("打卡: userId={}, date={}, 已打过={}", userId, today, alreadyChecked);
        return buildSummary(userId, today, alreadyChecked);
    }

    @Override
    public void autoCheckIn(Long userId) {
        // 位图已置位说明今天打过卡，但统计值仍可能落后于最新流水，
        // 所以这里不做"提前返回"的优化：upsert 是一条 SQL，重复执行只是覆盖成最新的正确值
        LocalDate today = LocalDate.now();
        try {
            checkInMapper.upsertTodayStats(userId, today);
            markBitmap(userId, today);
        } catch (Exception ex) {
            log.warn("自动打卡失败，不影响学习提交: userId={}, cause={}", userId, ex.getMessage());
        }
    }

    @Override
    public List<CheckInCalendarVO> calendar(CalendarQuery query) {
        Long userId = UserContext.requireUserId();
        YearMonth month = resolveMonth(query.getMonth());
        LocalDate from = month.atDay(1);
        LocalDate to = month.plusMonths(1).atDay(1);

        List<CheckInCalendarVO> rows = checkInMapper.selectByMonth(userId, from, to);
        Map<String, CheckInCalendarVO> recorded = new HashMap<>(rows.size() * 2);
        for (CheckInCalendarVO row : rows) {
            row.setChecked(true);
            recorded.put(row.getDate(), row);
        }

        // 补全整月：前端按数组长度直接画格子，不用自己处理缺日期
        List<CheckInCalendarVO> calendar = new ArrayList<>(month.lengthOfMonth());
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            String date = from.withDayOfMonth(day).toString();
            CheckInCalendarVO row = recorded.get(date);
            if (row == null) {
                row = CheckInCalendarVO.builder()
                        .date(date)
                        .checked(false)
                        .newCount(0)
                        .reviewCount(0)
                        .durationSeconds(0)
                        .build();
            }
            calendar.add(row);
        }
        return calendar;
    }

    @Override
    public CheckInSummaryVO summary() {
        return buildSummary(UserContext.requireUserId(), LocalDate.now(), false);
    }

    // ---------------- 内部 ----------------

    private CheckInSummaryVO buildSummary(Long userId, LocalDate today, boolean alreadyChecked) {
        boolean todayChecked = checkInMapper.countByUserAndDate(userId, today) > 0;

        // 今天没打卡时从昨天开始回溯：否则用户早上打开 App 会看到"连续 0 天"
        LocalDate cursor = todayChecked ? today : today.minusDays(1);
        Set<LocalDate> checkedDates = new HashSet<>(
                checkInMapper.selectRecentDates(userId, STREAK_LOOKBACK_LIMIT));
        int streak = 0;
        while (checkedDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }

        LocalDate monthStart = today.withDayOfMonth(1);
        int monthDays = checkInMapper.countByUserBetween(userId, monthStart, monthStart.plusMonths(1));
        int totalDays = checkInMapper.countByUser(userId);

        return CheckInSummaryVO.builder()
                .alreadyChecked(alreadyChecked)
                .todayChecked(todayChecked)
                .today(today)
                .currentStreak(streak)
                .monthDays(monthDays)
                .totalDays(totalDays)
                .build();
    }

    /** 月度位图：bit = 日 - 1；Redis 挂了只告警，位图本来就是可选加速层 */
    private void markBitmap(Long userId, LocalDate date) {
        try {
            String key = RedisKeys.checkInBitmap(userId, date.format(BITMAP_MONTH_FORMAT));
            redisTemplate.opsForValue().setBit(key, date.getDayOfMonth() - 1, true);
            redisTemplate.expire(key, BITMAP_TTL);
        } catch (Exception ex) {
            log.warn("打卡位图写入失败，不影响打卡结果: userId={}, cause={}", userId, ex.getMessage());
        }
    }

    private YearMonth resolveMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(month.trim(), MONTH_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "month 格式应为 yyyy-MM");
        }
    }
}
