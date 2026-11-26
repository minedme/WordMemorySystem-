package com.ljw.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改学习计划入参（{@code PUT /api/study-plans/{id}}）。
 *
 * <p>只允许改限额：换词书必须走"新建计划"（旧计划自动结束），
 * 否则已学进度挂在新词书上会造成统计口径错乱。</p>
 */
@Data
public class UpdatePlanCommand {

    @NotNull(message = "每日新词上限不能为空")
    @Min(value = 5, message = "每日新词上限不能小于 5")
    @Max(value = 100, message = "每日新词上限不能大于 100")
    private Integer dailyNewLimit;

    @NotNull(message = "每日复习上限不能为空")
    @Min(value = 10, message = "每日复习上限不能小于 10")
    @Max(value = 500, message = "每日复习上限不能大于 500")
    private Integer dailyReviewLimit;
}
