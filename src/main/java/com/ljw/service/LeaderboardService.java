package com.ljw.service;

import com.ljw.vo.LeaderboardVO;

/**
 * 排行榜服务：答题计分、Top N 查询、我的排名。
 *
 * <p>三个维度（周/月/总）共用同一套计分与查询逻辑，只有 Redis Key 不同。
 * 周榜按 ISO 周分桶、月榜按自然月分桶、总榜永久。</p>
 *
 * <p>榜单是<b>展示层</b>：Redis 丢了可以按 {@code study_record} 时间窗重算，
 * 所以计分失败只记日志，绝不能让答题接口失败。</p>
 */
public interface LeaderboardService {

    /**
     * 计分：每提交一个答案，三个榜各 +1。
     *
     * <p>由答题链路在事务提交后调用，失败只记 warn。</p>
     */
    void addScore(Long userId);

    /**
     * 取榜单 Top N 并附带我的排名。
     *
     * @param period WEEK / MONTH / ALL，null 默认 WEEK
     * @param limit  条数，null 默认 50，范围 1–100
     */
    LeaderboardVO list(String period, Integer limit);
}
