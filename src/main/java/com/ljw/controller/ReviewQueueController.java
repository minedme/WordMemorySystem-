package com.ljw.controller;

import com.ljw.common.context.UserContext;
import com.ljw.common.result.Result;
import com.ljw.service.ReviewScheduleService;
import com.ljw.vo.ReviewQueueSummaryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 复习队列接口（#28、#29），只操作当前登录用户自己的队列。
 *
 * <p>路径里没有 userId：取谁的队列由令牌决定，客户端无法指定别人的。
 * 这样连"越权访问要不要返回 403"这个问题都不存在。</p>
 *
 * <p>重建用 PUT 而非 POST：对同一用户来说重建是<b>幂等</b>的——执行一次和执行十次
 * 得到同一个队列，符合 PUT 的语义。</p>
 */
@RestController
@RequestMapping("/api/review-queue")
@RequiredArgsConstructor
public class ReviewQueueController {

    private final ReviewScheduleService reviewScheduleService;

    /**
     * 查询待复习概览：到期数、逾期数、今日已复习、额度、未来 7 天分布。
     *
     * <p>队列与库不一致时会自动重建一次，响应里 {@code queueRebuilt=true} 表示本次触发了修复。</p>
     */
    @GetMapping
    public Result<ReviewQueueSummaryVO> summary() {
        return Result.ok(reviewScheduleService.summary(UserContext.requireUserId()));
    }

    /**
     * 手动重建复习队列，返回重建后的概览。
     *
     * <p>返回 200 而非 204：客户端需要立刻拿到重建后的数字刷新页面，
     * 否则还得再发一次 GET。</p>
     */
    @PutMapping
    public Result<ReviewQueueSummaryVO> rebuild() {
        return Result.ok(reviewScheduleService.rebuild(UserContext.requireUserId()));
    }
}
