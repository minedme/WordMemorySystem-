package com.ljw.mapper;

import com.ljw.entity.StudyPlan;
import com.ljw.vo.PlanProgressVO;
import org.apache.ibatis.annotations.Param;

/**
 * 学习计划数据访问，SQL 见 {@code resources/mapper/study/StudyPlanMapper.xml}。
 *
 * <p>表上没有 {@code is_deleted}：计划结束是状态流转（{@code ACTIVE → FINISHED}），
 * 历史记录要保留，所以只做状态更新，永不物理删除。</p>
 *
 * <p>【强制】所有按 ID 的操作都必须带 {@code user_id} 条件，
 * 否则就是水平越权（拿到别人的计划 ID 就能改）。</p>
 */
public interface StudyPlanMapper {

    /** 按主键查（不过滤归属，调用方必须自己校验 user_id） */
    StudyPlan selectById(@Param("id") Long id);

    /** 查当前进行中的计划，同一用户最多一条（由 Service 用行锁保证） */
    StudyPlan selectActiveByUser(@Param("userId") Long userId);

    /** 新增计划，回填自增主键 */
    int insert(StudyPlan plan);

    /** 只改两个每日限额；计划必须是该用户且仍在进行中 */
    int updateLimits(@Param("id") Long id,
                     @Param("userId") Long userId,
                     @Param("dailyNewLimit") int dailyNewLimit,
                     @Param("dailyReviewLimit") int dailyReviewLimit);

    /** 结束该用户所有进行中的计划（换词书时自动结束旧计划） */
    int finishActiveByUser(@Param("userId") Long userId);

    /** 结束指定计划，带 user_id 条件防越权；返回 0 表示不属于该用户或已结束 */
    int finishById(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 计划进度聚合。
     *
     * <p>单条 SQL 用 {@code SUM(CASE WHEN ...)} 一次算出总数/已学/已掌握，
     * <b>禁止</b>拆成四次 count——那是四次全表扫描同一批数据。</p>
     *
     * <p>返回的是投影对象（只有三个统计字段），planId / bookName 由 Service 补齐。</p>
     */
    PlanProgressVO selectProgress(@Param("userId") Long userId, @Param("bookId") Long bookId);
}
