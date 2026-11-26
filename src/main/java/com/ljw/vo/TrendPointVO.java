package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 趋势点（{@code GET /api/statistics/trend}）。
 *
 * <p>没有学习记录的日期也会返回一条 {@code newCount=0, reviewCount=0}——
 * 折线图不能因为某天没学就断成两段。补零在 Service 里做，SQL 只返回真实有数据的日期。</p>
 *
 * <p><b>必须保留无参构造</b>：MyBatis 直接映射。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendPointVO {

    /** 日期，yyyy-MM-dd */
    private String date;

    /** 当天新学单词数 */
    private Integer newCount;

    /** 当天复习单词数 */
    private Integer reviewCount;
}
