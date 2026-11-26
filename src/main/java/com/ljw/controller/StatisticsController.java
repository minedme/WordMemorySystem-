package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.dto.RetentionQuery;
import com.ljw.dto.TrendQuery;
import com.ljw.service.StatisticsService;
import com.ljw.vo.RetentionBucketVO;
import com.ljw.vo.StatisticsOverviewVO;
import com.ljw.vo.SystemStatisticsVO;
import com.ljw.vo.TrendPointVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统计接口（#36-#38），只统计当前登录用户自己的数据。
 *
 * <p>{@code /system}（#43）是唯一的例外：它跨用户聚合、仅 ADMIN 可访问，
 * 与"我的学习情况"用的是不同的权限与缓存键（{@code stats:system}）。</p>
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /** 学习总览：已学 / 已掌握 / 学习中 / 到期 / 正确率（缓存 5 分钟） */
    @GetMapping("/overview")
    public Result<StatisticsOverviewVO> overview() {
        return Result.ok(statisticsService.overview());
    }

    /** 趋势：近 N 天每日新词与复习数，缺失日期补 0 */
    @GetMapping("/trend")
    public Result<List<TrendPointVO>> trend(TrendQuery query) {
        return Result.ok(statisticsService.trend(query));
    }

    /** 保持率：按当前间隔区间分桶的历史正确率，五个桶全部返回 */
    @GetMapping("/retention")
    public Result<List<RetentionBucketVO>> retention(RetentionQuery query) {
        return Result.ok(statisticsService.retention(query));
    }

    /** 后台系统统计：#43，仅 ADMIN */
    @GetMapping("/system")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<SystemStatisticsVO> system() {
        return Result.ok(statisticsService.system());
    }
}
