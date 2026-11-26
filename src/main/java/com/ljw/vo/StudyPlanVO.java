package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学习计划出参。
 *
 * <p>{@code bookName} 由 Service 单独查词书回填（详情类接口只有一条记录，
 * 不值得为它写联表 SQL）；{@code statusDesc} 是枚举中文描述，前端不必自己维护映射。</p>
 */
@Data
@Builder
public class StudyPlanVO {

    /** 计划 ID */
    private Long id;

    /** 词书 ID */
    private Long bookId;

    /** 词书名称，词书被删时返回"已删除词书" */
    private String bookName;

    /** 每日新词上限 */
    private Integer dailyNewLimit;

    /** 每日复习上限 */
    private Integer dailyReviewLimit;

    /** 状态码：ACTIVE / FINISHED */
    private String status;

    /** 状态中文描述 */
    private String statusDesc;

    /** 开始日期 */
    private LocalDate startDate;

    /** 创建时间 */
    private LocalDateTime gmtCreate;
}
