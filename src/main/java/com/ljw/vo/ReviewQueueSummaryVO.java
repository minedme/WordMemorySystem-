package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 复习队列汇总出参（{@code GET /api/review-queue}、{@code PUT /api/review-queue} 共用）。
 *
 * <p>三个数的口径必须分清，否则前端会算出负额度：</p>
 * <ul>
 *   <li>{@code pending}：<b>此刻已经到期</b>的词数（{@code next_review_at <= now}），会随钟表走动变化；</li>
 *   <li>{@code reviewedToday}：今天<b>已复习的次数</b>（流水计数，同一词复习两次算两次）；</li>
 *   <li>{@code remaining}：{@code dailyLimit - reviewedToday}，是"今天还能复习几个"，与 {@code pending} 无关。</li>
 * </ul>
 *
 * <p>{@code queueSize} 是 Redis ZSet 的成员数（含未来 30 天），比 {@code pending} 大是正常的；
 * 它存在的意义是让"队列是否与库一致"变得可观测。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewQueueSummaryVO {

    /** 当前已到期待复习词数 */
    private Integer pending;

    /**
     * 其中"今天 0 点之前就该复习"的逾期数（已包含在 {@code pending} 里，不是额外的一批）。
     *
     * <p>单独给这个数的原因：{@code upcoming} 的第一项只统计"今天到期"的，
     * 用户看到 {@code pending=50} 而今天柱子上只有 10 时，需要用 40 这个数字解释差额，
     * 否则会以为统计错了。</p>
     */
    private Integer overdue;

    /** 今日已复习次数（按 study_record 计数） */
    private Integer reviewedToday;

    /** 每日复习上限：取当前 ACTIVE 计划的值；无计划时按系统上限放行 */
    private Integer dailyLimit;

    /** 今日剩余可复习数 = max(dailyLimit - reviewedToday, 0) */
    private Integer remaining;

    /** Redis 队列成员总数（含未来 30 天），队列不可用时为 0 */
    private Integer queueSize;

    /**
     * 本次请求是否触发了队列重建。
     *
     * <p>只是诊断信息：正常轮询应该一直是 {@code false}，长期为 {@code true}
     * 说明 Redis 里的队列反复丢失（重启、被清、TTL 被误设），需要查基础设施而不是查业务。</p>
     */
    private Boolean queueRebuilt;

    /** 未来 7 天每天到期的词数（含今天，缺失日期补 0，保证前端柱状图不塌陷） */
    private List<ReviewDueBucketVO> upcoming;
}
