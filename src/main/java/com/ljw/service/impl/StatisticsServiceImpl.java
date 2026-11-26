package com.ljw.service.impl;

import com.ljw.common.constant.AppConstants;
import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.dto.RetentionQuery;
import com.ljw.dto.TrendQuery;
import com.ljw.entity.StatMetric;
import com.ljw.mapper.StatisticsMapper;
import com.ljw.service.StatisticsService;
import com.ljw.util.JsonUtils;
import com.ljw.vo.RetentionBucketVO;
import com.ljw.vo.StatisticsOverviewVO;
import com.ljw.vo.SystemStatisticsVO;
import com.ljw.vo.TrendPointVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计实现。
 *
 * <p>两处"补全"是刻意的：趋势补零、保持率补桶。前端拿到的一定是等长的数组，
 * 不需要为"今天没学"或"这个区间没数据"写额外分支——那种分支是最容易画出错图的地方。</p>
 *
 * <p>总览缓存 5 分钟（文档 8.2），答题后主动失效。缓存失效晚于数据变更的时间窗口，
 * 比"每次都算"带来的数据库压力更值得。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private static final Duration OVERVIEW_TTL = Duration.ofMinutes(5);

    /** 趋势默认天数 */
    private static final int TREND_DEFAULT_DAYS = 7;

    /** 保持率分桶顺序，必须与 SQL 里的 CASE 一致 */
    private static final List<String> RETENTION_BUCKETS =
            List.of("1-3", "4-7", "8-14", "15-30", "31+");

    private final StatisticsMapper statisticsMapper;
    private final StringRedisTemplate redisTemplate;
    private final JsonUtils jsonUtils;

    @Override
    public StatisticsOverviewVO overview() {
        Long userId = UserContext.requireUserId();
        StatisticsOverviewVO cached = readCache(userId);
        if (cached != null) {
            return cached;
        }

        StatisticsOverviewVO overview = statisticsMapper.selectOverview(userId, LocalDateTime.now());
        // 分母为 0 返回 0，不返回 null：前端格式化时不必判空
        overview.setAccuracy(percent(overview.getCorrectAnswers(), overview.getTotalAnswers()));
        writeCache(userId, overview);
        return overview;
    }

    @Override
    public List<TrendPointVO> trend(TrendQuery query) {
        Long userId = UserContext.requireUserId();
        int days = resolveDays(query.getDays());

        LocalDate end = LocalDate.now().plusDays(1);
        LocalDate start = end.minusDays(days);
        List<TrendPointVO> rows = statisticsMapper.selectDailyTrend(
                userId, start.atStartOfDay(), end.atStartOfDay());

        Map<String, TrendPointVO> counted = new HashMap<>(rows.size() * 2);
        for (TrendPointVO row : rows) {
            counted.put(row.getDate(), row);
        }

        List<TrendPointVO> trend = new ArrayList<>(days);
        for (int offset = 0; offset < days; offset++) {
            String date = start.plusDays(offset).toString();
            TrendPointVO row = counted.get(date);
            if (row == null) {
                row = TrendPointVO.builder().date(date).newCount(0).reviewCount(0).build();
            }
            trend.add(row);
        }
        return trend;
    }

    @Override
    public List<RetentionBucketVO> retention(RetentionQuery query) {
        Long userId = UserContext.requireUserId();
        LocalDateTime from = query.getFrom() == null ? null : query.getFrom().atStartOfDay();
        // to 是"含当天"，转成左闭右开的上界
        LocalDateTime to = query.getTo() == null ? null : query.getTo().plusDays(1).atStartOfDay();
        if (from != null && to != null && !from.isBefore(to)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "from 不能晚于 to");
        }

        List<RetentionBucketVO> rows = statisticsMapper.selectRetention(userId, from, to);
        Map<String, RetentionBucketVO> counted = new HashMap<>(rows.size() * 2);
        for (RetentionBucketVO row : rows) {
            row.setAccuracy(percent(row.getCorrectCount(), row.getTotalCount()));
            counted.put(row.getBucket(), row);
        }

        // 五个桶总是全部返回：没有数据的桶给 0，前端横轴才固定
        Map<String, RetentionBucketVO> ordered = new LinkedHashMap<>(RETENTION_BUCKETS.size() * 2);
        for (String bucket : RETENTION_BUCKETS) {
            RetentionBucketVO row = counted.get(bucket);
            ordered.put(bucket, row != null ? row : RetentionBucketVO.builder()
                    .bucket(bucket)
                    .correctCount(0)
                    .totalCount(0)
                    .accuracy(BigDecimal.ZERO.setScale(1))
                    .build());
        }
        return new ArrayList<>(ordered.values());
    }

    @Override
    public void evictOverview(Long userId) {
        try {
            redisTemplate.delete(RedisKeys.statsOverview(userId));
        } catch (Exception ex) {
            log.warn("统计缓存失效失败，最多多缓存 5 分钟: userId={}, cause={}", userId, ex.getMessage());
        }
    }

    @Override
    public SystemStatisticsVO system() {
        SystemStatisticsVO cached = readSystemCache();
        if (cached != null) {
            return cached;
        }

        Map<String, Long> metrics = new HashMap<>();
        for (StatMetric metric : statisticsMapper.selectSystemStats()) {
            metrics.put(metric.getMetric(), metric.getValue());
        }
        SystemStatisticsVO stats = SystemStatisticsVO.builder()
                .userCount(count(metrics, "users"))
                .wordCount(count(metrics, "words"))
                .bookCount(count(metrics, "books"))
                .recordCount(count(metrics, "records"))
                .activeToday(count(metrics, "activeToday"))
                .build();

        writeSystemCache(stats);
        return stats;
    }

    // ---------------- 内部 ----------------

    private int resolveDays(Integer days) {
        if (days == null) {
            return TREND_DEFAULT_DAYS;
        }
        if (days < 1) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "days 必须大于 0");
        }
        if (days > AppConstants.TREND_MAX_DAYS) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "days 不能超过 " + AppConstants.TREND_MAX_DAYS);
        }
        return days;
    }

    /** 百分比，保留 1 位小数；分母 <= 0 时返回 0.0（不返回 null） */
    private BigDecimal percent(Integer numerator, Integer denominator) {
        int num = numerator == null ? 0 : numerator;
        int den = denominator == null ? 0 : denominator;
        if (den <= 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(num)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(den), 1, RoundingMode.HALF_UP);
    }

    private StatisticsOverviewVO readCache(Long userId) {
        try {
            String json = redisTemplate.opsForValue().get(RedisKeys.statsOverview(userId));
            return json == null ? null : jsonUtils.fromJson(json, StatisticsOverviewVO.class);
        } catch (Exception ex) {
            log.warn("统计缓存读取失败，回落数据库: userId={}, cause={}", userId, ex.getMessage());
            return null;
        }
    }

    private void writeCache(Long userId, StatisticsOverviewVO overview) {
        try {
            redisTemplate.opsForValue()
                    .set(RedisKeys.statsOverview(userId), jsonUtils.toJson(overview), OVERVIEW_TTL);
        } catch (Exception ex) {
            log.warn("统计缓存写入失败，已忽略: userId={}, cause={}", userId, ex.getMessage());
        }
    }

    private SystemStatisticsVO readSystemCache() {
        try {
            String json = redisTemplate.opsForValue().get(RedisKeys.statsSystem());
            return json == null ? null : jsonUtils.fromJson(json, SystemStatisticsVO.class);
        } catch (Exception ex) {
            log.warn("系统统计缓存读取失败，回落数据库: cause={}", ex.getMessage());
            return null;
        }
    }

    private void writeSystemCache(SystemStatisticsVO stats) {
        try {
            redisTemplate.opsForValue()
                    .set(RedisKeys.statsSystem(), jsonUtils.toJson(stats), OVERVIEW_TTL);
        } catch (Exception ex) {
            log.warn("系统统计缓存写入失败，已忽略: cause={}", ex.getMessage());
        }
    }

    /** 指标缺失按 0 处理：某个 COUNT 没返回不该让整个接口 500 */
    private int count(Map<String, Long> metrics, String metric) {
        Long value = metrics.get(metric);
        return value == null ? 0 : value.intValue();
    }
}
