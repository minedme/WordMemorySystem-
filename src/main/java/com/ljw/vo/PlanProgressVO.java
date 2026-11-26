package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 计划进度出参（{@code GET /api/study-plans/{id}/progress}）。
 *
 * <p>{@code total}/{@code learned}/{@code mastered} 由一条聚合 SQL 直接映射进来，
 * 因此<b>必须保留无参构造</b>（MyBatis 反射实例化需要）；
 * 其余字段（planId、bookName、remaining、percent）在 Service 里补齐。</p>
 *
 * <p>口径：{@code learned} 只算 {@code status != NEW} 的词，
 * {@code mastered} 是 SM-2 判定为 MASTERED 的词（间隔 ≥21 天且连续答对 ≥5 次）。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanProgressVO {

    /** 计划 ID */
    private Long planId;

    /** 词书 ID */
    private Long bookId;

    /** 词书名称 */
    private String bookName;

    /** 词书内单词总数 */
    private Integer total;

    /** 已学（含已掌握） */
    private Integer learned;

    /** 已掌握 */
    private Integer mastered;

    /** 未学 = total - learned */
    private Integer remaining;

    /** 完成百分比（已学/总数，四舍五入到整数；总数为 0 时为 0） */
    private Integer percent;
}
