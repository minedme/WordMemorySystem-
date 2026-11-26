package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 系统统计（{@code GET /api/statistics/system}，仅 ADMIN）。
 *
 * <p>五个数字由一条 {@code UNION ALL} 语句算完：分五次查会拿到五个不同时刻的快照，
 * 而"用户数"和"学习记录数"本该是同一瞬间的状态。</p>
 *
 * <p><b>必须保留无参构造</b>：缓存反序列化需要。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemStatisticsVO {

    /** 用户数（未删除） */
    private Integer userCount;

    /** 单词数（未删除） */
    private Integer wordCount;

    /** 词书数（未删除） */
    private Integer bookCount;

    /** 学习记录数（累计流水） */
    private Integer recordCount;

    /** 今日活跃用户数（今天有答题流水的不重复用户） */
    private Integer activeToday;
}
