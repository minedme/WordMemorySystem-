package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学习计划实体，对应表 {@code user_study_plan}。
 *
 * <p>同一用户同时只允许 1 个 {@code ACTIVE} 计划，该约束由 Service 在事务内保证
 * （数据库不建唯一索引，因为要兼容多条 FINISHED 历史记录）。</p>
 */
@Data
public class StudyPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 词书 ID */
    private Long bookId;

    /** 每日新词上限（5-100） */
    private Integer dailyNewLimit;

    /** 每日复习上限（10-500） */
    private Integer dailyReviewLimit;

    /** 状态：ACTIVE / FINISHED，取值见 {@code StudyPlanStatus} */
    private String status;

    /** 开始日期 */
    private LocalDate startDate;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    /** 更新时间 */
    private LocalDateTime gmtModified;
}
