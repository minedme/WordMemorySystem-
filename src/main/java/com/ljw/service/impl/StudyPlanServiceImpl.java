package com.ljw.service.impl;

import com.ljw.common.context.UserContext;
import com.ljw.common.enums.StudyPlanStatus;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.config.StudyProperties;
import com.ljw.converter.StudyPlanConverter;
import com.ljw.dto.CreatePlanCommand;
import com.ljw.dto.UpdatePlanCommand;
import com.ljw.entity.StudyPlan;
import com.ljw.entity.WordBook;
import com.ljw.mapper.StudyPlanMapper;
import com.ljw.mapper.UserMapper;
import com.ljw.mapper.WordBookMapper;
import com.ljw.service.StudyPlanService;
import com.ljw.vo.PlanProgressVO;
import com.ljw.vo.StudyPlanVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;

/**
 * 学习计划实现。
 *
 * <p>三个关键约束：</p>
 * <ol>
 *   <li><b>ACTIVE 唯一</b>：先 {@code SELECT ... FOR UPDATE} 锁用户行再判断/结束旧计划，
 *       否则两个并发创建请求都读不到 ACTIVE，会各插一条，用户就有了两个进行中的计划；</li>
 *   <li><b>结束 ≠ 删除</b>：只改 {@code status}，{@code user_word_progress} 一个字节都不动，
 *       历史统计和"复习不依赖计划状态"都建立在这条上；</li>
 *   <li><b>越权即 404</b>：所有按 ID 的操作校验 {@code user_id}，不属于本人当作不存在，
 *       不返回 403——403 等于告诉对方"这个计划 ID 存在"。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudyPlanServiceImpl implements StudyPlanService {

    private final StudyPlanMapper studyPlanMapper;
    private final WordBookMapper wordBookMapper;
    private final UserMapper userMapper;
    private final StudyProperties studyProperties;

    @Override
    public StudyPlanVO myActive() {
        Long userId = UserContext.requireUserId();
        StudyPlan plan = studyPlanMapper.selectActiveByUser(userId);
        if (plan == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "尚未创建学习计划");
        }
        return toVO(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CreatePlanCommand command) {
        Long userId = UserContext.requireUserId();
        validateLimits(command.getDailyNewLimit(), command.getDailyReviewLimit());
        requireVisibleBook(command.getBookId());

        // 锁用户行：同一用户的并发建计划请求在这里排队，后面的才能看到前者插入的 ACTIVE
        userMapper.lockById(userId);

        StudyPlan active = studyPlanMapper.selectActiveByUser(userId);
        if (active != null) {
            if (Objects.equals(active.getBookId(), command.getBookId())) {
                throw new BusinessException(ResultCode.CONFLICT, "该词书已有进行中的学习计划");
            }
            // 换词书：结束旧计划但保留进度（进度按 user+word 存，与计划无关）
            studyPlanMapper.finishActiveByUser(userId);
            log.info("换词书，自动结束旧计划: userId={}, oldPlanId={}", userId, active.getId());
        }

        StudyPlan plan = new StudyPlan();
        plan.setUserId(userId);
        plan.setBookId(command.getBookId());
        plan.setDailyNewLimit(command.getDailyNewLimit());
        plan.setDailyReviewLimit(command.getDailyReviewLimit());
        plan.setStatus(StudyPlanStatus.ACTIVE.name());
        plan.setStartDate(LocalDate.now());
        studyPlanMapper.insert(plan);

        log.info("创建学习计划: planId={}, userId={}, bookId={}, 新词={}, 复习={}",
                plan.getId(), userId, plan.getBookId(),
                plan.getDailyNewLimit(), plan.getDailyReviewLimit());
        return plan.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyPlanVO update(Long id, UpdatePlanCommand command) {
        Long userId = UserContext.requireUserId();
        StudyPlan plan = requireOwnedPlan(id, userId);
        if (!StudyPlanStatus.ACTIVE.name().equals(plan.getStatus())) {
            throw new BusinessException(ResultCode.STATE_CONFLICT, "计划已结束，无法修改");
        }
        validateLimits(command.getDailyNewLimit(), command.getDailyReviewLimit());

        studyPlanMapper.updateLimits(id, userId,
                command.getDailyNewLimit(), command.getDailyReviewLimit());
        return toVO(studyPlanMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long id) {
        Long userId = UserContext.requireUserId();
        StudyPlan plan = requireOwnedPlan(id, userId);
        if (!StudyPlanStatus.ACTIVE.name().equals(plan.getStatus())) {
            // 已经结束：DELETE 语义幂等，直接返回成功，不报 409
            return;
        }
        studyPlanMapper.finishById(id, userId);
        log.info("结束学习计划: planId={}, userId={}", id, userId);
    }

    @Override
    public PlanProgressVO progress(Long id) {
        Long userId = UserContext.requireUserId();
        StudyPlan plan = requireOwnedPlan(id, userId);

        PlanProgressVO progress = studyPlanMapper.selectProgress(userId, plan.getBookId());
        int total = progress.getTotal() == null ? 0 : progress.getTotal();
        int learned = progress.getLearned() == null ? 0 : progress.getLearned();
        int mastered = progress.getMastered() == null ? 0 : progress.getMastered();

        progress.setPlanId(plan.getId());
        progress.setBookId(plan.getBookId());
        progress.setBookName(resolveBookName(plan.getBookId()));
        progress.setTotal(total);
        progress.setLearned(learned);
        progress.setMastered(mastered);
        progress.setRemaining(Math.max(total - learned, 0));
        progress.setPercent(total == 0 ? 0 : (int) Math.round(learned * 100.0 / total));
        return progress;
    }

    /** 归属校验：不存在与不属于本人一律 404 */
    private StudyPlan requireOwnedPlan(Long id, Long userId) {
        StudyPlan plan = studyPlanMapper.selectById(id);
        if (plan == null || !Objects.equals(plan.getUserId(), userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学习计划不存在");
        }
        return plan;
    }

    /** 计划只能建在"能看到"的词书上：私有词书只有管理员能选 */
    private WordBook requireVisibleBook(Long bookId) {
        WordBook book = wordBookMapper.selectById(bookId);
        if (book == null || (!Boolean.TRUE.equals(book.getIsPublic()) && !UserContext.isAdmin())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "词书不存在");
        }
        return book;
    }

    /**
     * 限额双重校验：注解管粗边界，配置管"运营收紧后的边界"，取更严格的一方。
     * 只靠注解的话，把 {@code app.study.new-limit-max} 调小之后旧客户端仍然能传大值。
     */
    private void validateLimits(Integer dailyNewLimit, Integer dailyReviewLimit) {
        if (dailyNewLimit == null || dailyReviewLimit == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "每日限额不能为空");
        }
        if (dailyNewLimit < studyProperties.getNewLimitMin()
                || dailyNewLimit > studyProperties.getNewLimitMax()) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "每日新词上限需在 " + studyProperties.getNewLimitMin()
                            + "-" + studyProperties.getNewLimitMax() + " 之间");
        }
        if (dailyReviewLimit < studyProperties.getReviewLimitMin()
                || dailyReviewLimit > studyProperties.getReviewLimitMax()) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "每日复习上限需在 " + studyProperties.getReviewLimitMin()
                            + "-" + studyProperties.getReviewLimitMax() + " 之间");
        }
    }

    private StudyPlanVO toVO(StudyPlan plan) {
        return StudyPlanConverter.toVO(plan, resolveBookName(plan.getBookId()));
    }

    private String resolveBookName(Long bookId) {
        WordBook book = wordBookMapper.selectById(bookId);
        return book == null ? "已删除词书" : book.getName();
    }
}
