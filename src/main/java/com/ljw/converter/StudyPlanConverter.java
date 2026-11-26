package com.ljw.converter;

import com.ljw.common.enums.StudyPlanStatus;
import com.ljw.entity.StudyPlan;
import com.ljw.vo.StudyPlanVO;

/**
 * 学习计划 DO → VO 转换。
 *
 * <p>{@code bookName} 需要查库，由调用方传入；转换器本身保持无依赖、可静态调用。</p>
 */
public final class StudyPlanConverter {

    private StudyPlanConverter() {
    }

    public static StudyPlanVO toVO(StudyPlan plan, String bookName) {
        if (plan == null) {
            return null;
        }
        StudyPlanStatus status = StudyPlanStatus.of(plan.getStatus());
        return StudyPlanVO.builder()
                .id(plan.getId())
                .bookId(plan.getBookId())
                .bookName(bookName)
                .dailyNewLimit(plan.getDailyNewLimit())
                .dailyReviewLimit(plan.getDailyReviewLimit())
                .status(status.name())
                .statusDesc(status.getDesc())
                .startDate(plan.getStartDate())
                .gmtCreate(plan.getGmtCreate())
                .build();
    }
}
