package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 待复习分布里的一个桶：某一天有多少个词到期。
 *
 * <p><b>必须保留无参构造</b>：MyBatis 用反射实例化后按列名赋值，
 * 只有 {@code @Builder} 的类没有默认构造，会直接抛
 * {@code no Creators, like default constructor}（M2 缓存反序列化踩过同一个坑）。</p>
 *
 * <p>{@code dueDate} 是 {@code yyyy-MM-dd} 字符串而非 {@code LocalDate}：
 * 统计口径按服务器所在时区切天，序列化成字符串后前端不必再做时区换算。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewDueBucketVO {

    /** 到期日期，yyyy-MM-dd（服务器时区） */
    private String dueDate;

    /** 当天到期词数 */
    private Integer count;
}
