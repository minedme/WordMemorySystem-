package com.ljw.service;

import com.ljw.dto.RetentionQuery;
import com.ljw.dto.TrendQuery;
import com.ljw.vo.RetentionBucketVO;
import com.ljw.vo.StatisticsOverviewVO;
import com.ljw.vo.SystemStatisticsVO;
import com.ljw.vo.TrendPointVO;

import java.util.List;

/**
 * 统计服务：学习总览、趋势、保持率。
 *
 * <p>口径统一以 {@code study_record}（流水）与 {@code user_word_progress}（当前状态）为准：
 * 前者回答"每天做了多少"，后者回答"现在处于什么水平"，两者不混用。</p>
 */
public interface StatisticsService {

    /** 学习总览，缓存 5 分钟 */
    StatisticsOverviewVO overview();

    /** 近 N 天每日新词/复习数，缺失日期补 0 */
    List<TrendPointVO> trend(TrendQuery query);

    /** 按当前间隔区间分桶的历史正确率，五个桶总是全部返回 */
    List<RetentionBucketVO> retention(RetentionQuery query);

    /**
     * 失效总览缓存。
     *
     * <p>答题链路在事务提交后调用——不失效的话用户学完 20 个词回到统计页，
     * 5 分钟内看到的还是学之前的数字。</p>
     */
    void evictOverview(Long userId);

    /**
     * 后台系统统计（仅 ADMIN），缓存 5 分钟。
     *
     * <p>五个计数用一条 {@code UNION ALL} 取得同一时刻的快照，不缓存的话
     * 每次打开后台都要扫一遍流水表。</p>
     */
    SystemStatisticsVO system();
}
