package com.ljw.service.impl;

import com.ljw.common.constant.RedisKeys;
import com.ljw.common.enums.SessionType;
import com.ljw.config.StudyProperties;
import com.ljw.entity.StudyPlan;
import com.ljw.entity.UserWordProgress;
import com.ljw.mapper.StudyPlanMapper;
import com.ljw.mapper.StudyRecordMapper;
import com.ljw.mapper.UserWordProgressMapper;
import com.ljw.service.ReviewScheduleService;
import com.ljw.vo.ReviewDueBucketVO;
import com.ljw.vo.ReviewQueueSummaryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 复习调度实现。
 *
 * <p>核心不变量：<b>{@code ZCOUNT 0 now} 必须等于库里的到期数</b>。两边不一致只有两种原因——
 * 队列丢了（Redis 重启、被清、重建中断）或者队列脏了（提交答案时 ZADD 失败，score 停在旧值）。
 * 两种都靠"以库为准重建"修掉，所以这里没有需要人工介入的"队列异常"分支。</p>
 *
 * <p>重建用"写临时键 + RENAME"而不是"先 delete 再写"：分批写几千个成员要几十毫秒，
 * 先删的话这段时间读者会看到空队列；RENAME 让切换是一瞬间的事，读者全程看到完整数据。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewScheduleServiceImpl implements ReviewScheduleService {

    /** 重建时向前看的天数：只物化 30 天内到期的，避免把十万个词塞进一个 ZSet */
    private static final int QUEUE_LOOKAHEAD_DAYS = 30;

    /**
     * 单次重建最多物化的成员数。
     *
     * <p>文档 8.4 把 5 万定为大 Key 红线，但重建是同步发生在 HTTP 请求里的：
     * 5 万行查询 + 100 次 ZADD 会让接口卡上一两秒。5000 已经覆盖"一天要复习的量"
     * 一个数量级以上；超出这个数的账号直接放弃队列、全部走 MySQL（见 {@link #takeDue}）。</p>
     */
    private static final int QUEUE_MATERIALIZE_MAX = 5000;

    /** 概览里展示的未来天数（含今天） */
    private static final int UPCOMING_DAYS = 7;

    /** 单次 ZADD 的成员数 */
    private static final int ZADD_BATCH = 500;

    private final UserWordProgressMapper progressMapper;
    private final StudyPlanMapper studyPlanMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final StringRedisTemplate redisTemplate;
    private final StudyProperties studyProperties;

    @Override
    public ReviewQueueSummaryVO summary(Long userId) {
        return buildSummary(userId, inspectQueue(userId, false));
    }

    @Override
    public ReviewQueueSummaryVO rebuild(Long userId) {
        QueueState state = inspectQueue(userId, true);
        log.info("手动重建复习队列: userId={}, 成员数={}", userId, state.queueSize());
        return buildSummary(userId, state);
    }

    @Override
    public List<Long> takeDue(Long userId, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        long now = System.currentTimeMillis();
        String key = RedisKeys.reviewDue(userId);
        try {
            // 先确认"库里确实有到期的"，顺便拿到可信的到期数
            int pending = progressMapper.countDue(userId, LocalDateTime.now());
            if (pending <= 0) {
                return List.of();
            }
            // 队列装不下（逾期词超过物化上限）时它一定不全，取词交给 MySQL，
            // 否则超出上限的那部分永远排不进 ZRANGEBYSCORE 的窗口
            if (pending > QUEUE_MATERIALIZE_MAX) {
                log.debug("到期数超过队列容量，直接查库: userId={}, pending={}", userId, pending);
                return progressMapper.selectDueWordIds(userId, LocalDateTime.now(), limit);
            }
            Long queueDue = redisTemplate.opsForZSet().count(key, 0, now);
            if (queueDue == null || queueDue.intValue() != pending) {
                log.info("复习队列与库不一致，先重建: userId={}, 队列={}, 库={}", userId, queueDue, pending);
                rebuildQueue(userId);
            }
            Set<String> members = redisTemplate.opsForZSet().rangeByScore(key, 0, now, 0, limit);
            if (members != null && !members.isEmpty()) {
                return members.stream().map(Long::valueOf).toList();
            }
            log.warn("队列与库已对齐但仍取不到到期词，回落 MySQL: userId={}, pending={}", userId, pending);
        } catch (Exception ex) {
            log.warn("复习队列读取失败，本次回落 MySQL: userId={}, cause={}", userId, ex.getMessage());
        }
        return progressMapper.selectDueWordIds(userId, LocalDateTime.now(), limit);
    }

    // ---------------- 内部实现 ----------------

    /**
     * 核对队列并（必要时）重建。
     *
     * @param force true 表示无条件重建（手动重建接口）
     */
    private QueueState inspectQueue(Long userId, boolean force) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();

        // 库里的数字先取：Redis 挂了这两个查询也能让概览正常工作
        int pending = progressMapper.countDue(userId, now);
        int overdue = progressMapper.countDue(userId, today.atStartOfDay());

        String key = RedisKeys.reviewDue(userId);
        int queueSize = 0;
        boolean rebuilt = false;
        try {
            Long size = redisTemplate.opsForZSet().size(key);
            Long queueDue = redisTemplate.opsForZSet().count(key, 0, System.currentTimeMillis());
            queueSize = size == null ? 0 : size.intValue();
            // 库里超过物化上限时队列注定只装得下前 N 个，别因此每次都重建
            int expected = Math.min(pending, QUEUE_MATERIALIZE_MAX);
            int dueInQueue = queueDue == null ? 0 : queueDue.intValue();
            if (force || dueInQueue != expected) {
                queueSize = rebuildQueue(userId);
                rebuilt = true;
            }
        } catch (Exception ex) {
            log.warn("复习队列不可用，概览改用 MySQL 计数: userId={}, cause={}", userId, ex.getMessage());
            if (force) {
                queueSize = rebuildQueue(userId);
                rebuilt = true;
            }
        }
        return new QueueState(pending, overdue, queueSize, rebuilt);
    }

    private ReviewQueueSummaryVO buildSummary(Long userId, QueueState state) {
        StudyPlan plan = studyPlanMapper.selectActiveByUser(userId);
        // 无计划不等于不能复习（计划结束后的历史词仍要复习），按系统上限放行
        int dailyLimit = plan != null ? plan.getDailyReviewLimit() : studyProperties.getReviewLimitMax();
        int reviewedToday = studyRecordMapper.countByUserAndActionOnDate(
                userId, SessionType.REVIEW.name(), LocalDate.now());

        return ReviewQueueSummaryVO.builder()
                .pending(state.pending())
                .overdue(state.overdue())
                .reviewedToday(reviewedToday)
                .dailyLimit(dailyLimit)
                .remaining(Math.max(dailyLimit - reviewedToday, 0))
                .queueSize(state.queueSize())
                .queueRebuilt(state.rebuilt())
                .upcoming(buildUpcoming(userId))
                .build();
    }

    /** 未来 7 天分布，缺失日期补 0——柱状图不能因为某天没人到期就断掉 */
    private List<ReviewDueBucketVO> buildUpcoming(Long userId) {
        LocalDate today = LocalDate.now();
        List<ReviewDueBucketVO> rows = progressMapper.countDueByDay(
                userId, today.atStartOfDay(), today.plusDays(UPCOMING_DAYS).atStartOfDay());

        Map<String, Integer> counted = new HashMap<>(UPCOMING_DAYS * 2);
        for (ReviewDueBucketVO row : rows) {
            counted.put(row.getDueDate(), row.getCount());
        }

        List<ReviewDueBucketVO> upcoming = new ArrayList<>(UPCOMING_DAYS);
        for (int offset = 0; offset < UPCOMING_DAYS; offset++) {
            String date = today.plusDays(offset).toString();
            upcoming.add(ReviewDueBucketVO.builder()
                    .dueDate(date)
                    .count(counted.getOrDefault(date, 0))
                    .build());
        }
        return upcoming;
    }

    /**
     * 全量重建，返回写入的成员数；Redis 不可用时返回 0 且不抛异常。
     *
     * <p>写临时键再 RENAME：重建过程中读者看到的是旧队列，切换原子完成。</p>
     */
    private int rebuildQueue(Long userId) {
        String key = RedisKeys.reviewDue(userId);
        String tmpKey = key + ":rebuilding:" + UUID.randomUUID().toString().substring(0, 8);
        int written = 0;
        try {
            List<UserWordProgress> due = progressMapper.selectDueWithin(
                    userId, LocalDateTime.now().plusDays(QUEUE_LOOKAHEAD_DAYS), QUEUE_MATERIALIZE_MAX);
            if (due.isEmpty()) {
                // 没有可物化的成员：清空旧键即可，不能 RENAME 一个不存在的临时键
                redisTemplate.delete(key);
                return 0;
            }

            List<ZSetOperations.TypedTuple<String>> batch = new ArrayList<>(ZADD_BATCH);
            for (UserWordProgress progress : due) {
                long score = progress.getNextReviewAt().atZone(ZoneId.systemDefault())
                        .toInstant().toEpochMilli();
                batch.add(ZSetOperations.TypedTuple.of(String.valueOf(progress.getWordId()), (double) score));
                if (batch.size() >= ZADD_BATCH) {
                    redisTemplate.opsForZSet().add(tmpKey, new LinkedHashSet<>(batch));
                    written += batch.size();
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                redisTemplate.opsForZSet().add(tmpKey, new LinkedHashSet<>(batch));
                written += batch.size();
            }

            redisTemplate.rename(tmpKey, key);
            log.info("复习队列已重建: userId={}, 成员数={}", userId, written);
            return written;
        } catch (Exception ex) {
            log.warn("复习队列重建失败，本次回落 MySQL: userId={}, cause={}", userId, ex.getMessage());
            return 0;
        } finally {
            try {
                // RENAME 成功后临时键已不存在，delete 返回 false；中途失败时才真正清掉残骸
                redisTemplate.delete(tmpKey);
            } catch (Exception ignore) {
                // 清理失败不影响主流程
            }
        }
    }

    /** 一次核对的结果，避免 summary 里重复查库 */
    private record QueueState(int pending, int overdue, int queueSize, boolean rebuilt) {
    }
}
