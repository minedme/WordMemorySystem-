package com.ljw.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 排行榜响应（{@code GET /api/leaderboards}）。
 *
 * <p>把"Top N"和"我的排名"放在同一个响应里：前端一次请求就能渲染榜单并对底部
 * "我的排名"定位。分成两个接口的话，未上榜的情况还要额外处理 404。</p>
 *
 * <p>{@code myRank}/{@code myScore} 为 {@code null} 表示未上榜（本周/本月还没学过），
 * 前端展示"暂未上榜"而不是"第 0 名"。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardVO {

    /** 维度：WEEK / MONTH / ALL */
    private String period;

    /** 维度中文描述 */
    private String periodDesc;

    /** 榜单条目，按学习量降序 */
    private List<LeaderboardItemVO> items;

    /**
     * 我的名次（从 1 开始），未上榜为 <b>显式 null</b>。
     *
     * <p>全局序列化是 {@code non_null}，这里必须覆盖成 {@code ALWAYS}：
     * 前端要区分"没上榜"和"字段改名了/被裁掉了"，靠字段缺失判断太脆弱。</p>
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Integer myRank;

    /** 我的学习量，未上榜为显式 null */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Integer myScore;
}
