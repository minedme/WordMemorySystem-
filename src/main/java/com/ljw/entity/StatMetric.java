package com.ljw.entity;

import lombok.Data;

/**
 * 一条 {@code UNION ALL} 统计结果的投影：指标名 + 数值。
 *
 * <p>存在的意义是避免把 {@code List<Map<String, Object>>} 一路传下去——
 * 那样每个取值点都要 {@code (Number) row.get("value")}，一处写错就是运行时
 * {@code ClassCastException}。</p>
 */
@Data
public class StatMetric {

    /** 指标名，如 users / words / books / records / activeToday */
    private String metric;

    /** 计数值 */
    private Long value;
}
