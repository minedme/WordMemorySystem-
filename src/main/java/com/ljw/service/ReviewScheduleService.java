package com.ljw.service;

import com.ljw.vo.ReviewQueueSummaryVO;

import java.util.List;

/**
 * 复习调度服务：到期概览、队列重建、到期取词。
 *
 * <p>定位：<b>Redis 是加速层，MySQL 是唯一可信来源</b>。所以这里的每个读方法
 * 都会拿库里的到期数去核对队列，不一致就重建——"队列丢了"在业务上不是一个需要人工介入的故障，
 * 而是一次自动修复。</p>
 *
 * <p>取词的调用方是学习会话（M4）；概览与手动重建的调用方是 {@code /api/review-queue}（M5）。</p>
 */
public interface ReviewScheduleService {

    /**
     * 到期概览。必要时会顺带重建队列（{@code queueRebuilt=true}）。
     *
     * @param userId 当前登录用户
     */
    ReviewQueueSummaryVO summary(Long userId);

    /**
     * 手动全量重建队列，返回重建后的概览。
     *
     * <p>幂等：同一用户连点多次，结果一致，只是多做几次全量扫描。</p>
     */
    ReviewQueueSummaryVO rebuild(Long userId);

    /**
     * 取已到期的复习词 ID，按到期时间升序。
     *
     * <p>先核对 Redis 与 MySQL 的到期数：不一致就先重建再取，避免把过期的 score
     * 当成"该复习了"重复推给用户。核对本身是一次索引范围计数，成本远低于一次全表取词。</p>
     *
     * @param limit 最多取几个
     */
    List<Long> takeDue(Long userId, int limit);
}
