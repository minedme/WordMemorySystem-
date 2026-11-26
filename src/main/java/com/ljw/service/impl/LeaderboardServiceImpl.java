package com.ljw.service.impl;

import com.ljw.common.constant.AppConstants;
import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.enums.LeaderboardPeriod;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.entity.User;
import com.ljw.mapper.UserMapper;
import com.ljw.service.LeaderboardService;
import com.ljw.vo.LeaderboardItemVO;
import com.ljw.vo.LeaderboardVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 排行榜实现。
 *
 * <p>ZSet 的 member 是 <b>userId 字符串</b>，score 是学习量。查询时先取 Top N 的 member，
 * 再<b>一次</b> {@code IN} 查出昵称头像——绝不能对每个成员查一次用户表。</p>
 *
 * <p>TTL 只在"这个人在这个榜上第一次得分"时设置（{@code incrementScore} 返回 1.0 的时刻）。
 * 如果每次答题都 {@code EXPIRE}，周榜会被无限续期，永远不过期，也永远清不掉上周的数据。</p>
 *
 * <p>ISO 周用 {@link WeekFields#ISO} 计算，不能用 {@code DateTimeFormatter} 的 {@code ww}：
 * 后者跟随 Locale，美式周从周日起算，会把周日算进下一周。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LeaderboardServiceImpl implements LeaderboardService {

    /** 周榜 TTL：14 天，够看完上一周 */
    private static final Duration WEEK_TTL = Duration.ofDays(14);

    /** 月榜 TTL：40 天，够看完上个月 */
    private static final Duration MONTH_TTL = Duration.ofDays(40);

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM", Locale.ROOT);

    private final StringRedisTemplate redisTemplate;
    private final UserMapper userMapper;

    @Override
    public void addScore(Long userId) {
        for (LeaderboardPeriod period : LeaderboardPeriod.values()) {
            try {
                increase(period, userId);
            } catch (Exception ex) {
                // 三个榜互相独立：一个失败不影响另外两个，更不影响答题结果
                log.warn("排行榜计分失败: period={}, userId={}, cause={}",
                        period, userId, ex.getMessage());
            }
        }
    }

    @Override
    public LeaderboardVO list(String period, Integer limit) {
        Long userId = UserContext.requireUserId();
        LeaderboardPeriod dimension = period == null || period.isBlank()
                ? LeaderboardPeriod.WEEK
                : LeaderboardPeriod.of(period);
        int size = resolveLimit(limit);

        String key = keyOf(dimension);
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(key, 0, size - 1L);

        List<LeaderboardItemVO> items = assemble(tuples, userId);
        Long zeroBasedRank = redisTemplate.opsForZSet().reverseRank(key, String.valueOf(userId));
        Double myScore = redisTemplate.opsForZSet().score(key, String.valueOf(userId));

        return LeaderboardVO.builder()
                .period(dimension.name())
                .periodDesc(dimension.getDesc())
                .items(items)
                // 未上榜返回 null 而不是 0：前端要区分"第 0 名"和"没上榜"
                .myRank(zeroBasedRank == null ? null : zeroBasedRank.intValue() + 1)
                .myScore(myScore == null ? null : myScore.intValue())
                .build();
    }

    // ---------------- 内部 ----------------

    private void increase(LeaderboardPeriod period, Long userId) {
        String key = keyOf(period);
        Double score = redisTemplate.opsForZSet().incrementScore(key, String.valueOf(userId), 1);
        Duration ttl = ttlOf(period);
        if (ttl == null || score == null || score != 1.0) {
            // 总榜永久不过期；非首次得分说明 TTL 早就设过了
            return;
        }
        Long remaining = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        if (remaining == null || remaining < 0) {
            redisTemplate.expire(key, ttl);
        }
    }

    /**
     * 组装 Top N。
     *
     * <p>批量查用户只查一次；查不到的（账号已物理删除）用"已注销用户"占位，
     * 不能让整个榜单因为一个坏数据 500。</p>
     */
    private List<LeaderboardItemVO> assemble(Set<ZSetOperations.TypedTuple<String>> tuples, Long currentUserId) {
        if (tuples == null || tuples.isEmpty()) {
            return List.of();
        }

        List<Long> userIds = new ArrayList<>(tuples.size());
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            try {
                userIds.add(Long.valueOf(tuple.getValue()));
            } catch (NumberFormatException ex) {
                log.warn("排行榜存在非数字成员，已跳过: member={}", tuple.getValue());
            }
        }

        Map<Long, User> users = new HashMap<>(userIds.size() * 2);
        if (!userIds.isEmpty()) {
            for (User user : userMapper.selectByIds(userIds)) {
                users.put(user.getId(), user);
            }
        }

        List<LeaderboardItemVO> items = new ArrayList<>(tuples.size());
        int rank = 0;
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            rank++;
            long memberId;
            try {
                memberId = Long.parseLong(tuple.getValue());
            } catch (NumberFormatException ex) {
                rank--;
                continue;
            }
            User user = users.get(memberId);
            items.add(LeaderboardItemVO.builder()
                    .rank(rank)
                    .nickname(user == null ? "已注销用户" : user.getNickname())
                    .avatar(user == null ? null : user.getAvatar())
                    .score(tuple.getScore() == null ? 0 : tuple.getScore().intValue())
                    .isMe(memberId == currentUserId)
                    .build());
        }
        return items;
    }

    private int resolveLimit(Integer limit) {
        if (limit == null) {
            return AppConstants.LEADERBOARD_DEFAULT_LIMIT;
        }
        if (limit < 1) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "limit 必须大于 0");
        }
        if (limit > AppConstants.LEADERBOARD_MAX_LIMIT) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "limit 不能超过 " + AppConstants.LEADERBOARD_MAX_LIMIT);
        }
        return limit;
    }

    private String keyOf(LeaderboardPeriod period) {
        LocalDate today = LocalDate.now();
        return switch (period) {
            case WEEK -> RedisKeys.rankWeek(isoWeek(today));
            case MONTH -> RedisKeys.rankMonth(today.format(MONTH_FORMAT));
            case ALL -> RedisKeys.rankAll();
        };
    }

    private Duration ttlOf(LeaderboardPeriod period) {
        return switch (period) {
            case WEEK -> WEEK_TTL;
            case MONTH -> MONTH_TTL;
            case ALL -> null;
        };
    }

    /** ISO 周标识，如 2026-W48；跨年时用 weekBasedYear，避免 1 月 1 日算进上一年 */
    private String isoWeek(LocalDate date) {
        int year = date.get(WeekFields.ISO.weekBasedYear());
        int week = date.get(WeekFields.ISO.weekOfWeekBasedYear());
        return String.format("%d-W%02d", year, week);
    }
}
