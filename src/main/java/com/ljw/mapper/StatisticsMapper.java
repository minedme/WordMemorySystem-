package com.ljw.mapper;

import com.ljw.entity.StatMetric;
import com.ljw.vo.RetentionBucketVO;
import com.ljw.vo.StatisticsOverviewVO;
import com.ljw.vo.TrendPointVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统计查询，SQL 见 {@code resources/mapper/statistics/StatisticsMapper.xml}。
 *
 * <p>【强制】每个统计指标都用<b>一条聚合 SQL</b> 算完，不许"分成四次 count 再相加"：
 * 多次查询之间存在时间窗口，答对一次可能让"已学"和"正确率"来自两个不同的快照。</p>
 */
public interface StatisticsMapper {

    /**
     * 学习总览：六个计数一次算完。
     *
     * @param now 判断"已到期"的时间点，由调用方传入而不是用 {@code NOW()}，
     *            这样同一次请求里的口径完全一致
     */
    StatisticsOverviewVO selectOverview(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    /**
     * 按天统计新词与复习数（{@code from} 含、{@code to} 不含）。
     *
     * <p>只返回真实有流水的日期，补零由 Service 完成。</p>
     */
    List<TrendPointVO> selectDailyTrend(@Param("userId") Long userId,
                                        @Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    /**
     * 按间隔区间分桶的历史正确率。
     *
     * @param from 只统计 {@code last_review_at >= from} 的进度，null 表示不限
     * @param to   只统计 {@code last_review_at < to} 的进度，null 表示不限
     */
    List<RetentionBucketVO> selectRetention(@Param("userId") Long userId,
                                            @Param("from") LocalDateTime from,
                                            @Param("to") LocalDateTime to);

    /**
     * 后台系统统计：五个计数用一条 {@code UNION ALL} 完成。
     *
     * <p>分五次查询会拿到五个不同时刻的快照，而"用户数"和"学习记录数"
     * 本该是同一瞬间的状态。返回的是"指标名 → 值"的窄表，Service 再映射成 VO。</p>
     */
    List<StatMetric> selectSystemStats();
}
