package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 保持率分桶（{@code GET /api/statistics/retention}）。
 *
 * <p>按当前进度的 {@code interval_days} 分桶，统计各间隔区间的历史正确率。
 * 五个桶<b>总是全部返回</b>（没数据的桶正确率给 0），前端柱状图的横轴才是固定的。</p>
 *
 * <p><b>必须保留无参构造</b>：MyBatis 直接映射。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetentionBucketVO {

    /** 间隔区间：1-3 / 4-7 / 8-14 / 15-30 / 31+ */
    private String bucket;

    /** 该区间累计答对次数 */
    private Integer correctCount;

    /** 该区间累计答题次数 */
    private Integer totalCount;

    /** 正确率百分比，保留 1 位小数；无数据为 0 */
    private BigDecimal accuracy;
}
