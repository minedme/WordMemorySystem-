package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.service.LeaderboardService;
import com.ljw.vo.LeaderboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 排行榜接口（#39）。
 *
 * <p>"我的排名"和榜单在同一个响应里返回，不是单独一个接口：
 * 前端渲染榜单和底部"我的排名"是同一屏，拆开只会多一次请求和一次未上榜分支。</p>
 */
@RestController
@RequestMapping("/api/leaderboards")
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    /**
     * 取榜单。
     *
     * @param period WEEK（默认）/ MONTH / ALL
     * @param limit  条数，默认 50，上限 100
     */
    @GetMapping
    public Result<LeaderboardVO> list(@RequestParam(required = false) String period,
                                      @RequestParam(required = false) Integer limit) {
        return Result.ok(leaderboardService.list(period, limit));
    }
}
