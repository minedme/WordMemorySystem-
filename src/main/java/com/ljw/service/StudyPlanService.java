package com.ljw.service;

import com.ljw.dto.CreatePlanCommand;
import com.ljw.dto.UpdatePlanCommand;
import com.ljw.vo.PlanProgressVO;
import com.ljw.vo.StudyPlanVO;

/**
 * 学习计划服务：查询进行中的计划、创建/改限额/结束、进度聚合。
 *
 * <p>【强制】"同一用户同时只有 1 个 ACTIVE 计划"是跨表约束，数据库无法用唯一索引表达
 * （要兼容多条 FINISHED 历史），只能靠"用户行锁 + 先结束旧计划再插入"在事务内保证。</p>
 */
public interface StudyPlanService {

    /** 当前进行中的计划；没有则 404，前端据此引导创建 */
    StudyPlanVO myActive();

    /** 创建计划，返回主键；同词书已有 ACTIVE 计划返回 409，换词书则自动结束旧计划 */
    Long create(CreatePlanCommand command);

    /** 修改每日限额（仅 ACTIVE 计划） */
    StudyPlanVO update(Long id, UpdatePlanCommand command);

    /** 结束计划：状态置 FINISHED，已产生的复习进度保留 */
    void finish(Long id);

    /** 计划进度：总数 / 已学 / 已掌握 / 未学 / 百分比 */
    PlanProgressVO progress(Long id);
}
