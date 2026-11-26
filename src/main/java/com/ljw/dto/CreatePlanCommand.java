package com.ljw.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建学习计划入参（{@code POST /api/study-plans}）。
 *
 * <p>{@code startDate} 不由前端传：计划一旦创建就是"今天开始"，
 * 允许传日期只会带来"日期在未来但计划已生效"这种自相矛盾的状态。</p>
 *
 * <p>限额的注解边界是<b>粗筛</b>，Service 还会按 {@code app.study.*} 再校验一次——
 * 配置调小后旧客户端传大值必须被拦下，取两者更严格的一方。</p>
 */
@Data
public class CreatePlanCommand {

    @NotNull(message = "bookId 不能为空")
    private Long bookId;

    @NotNull(message = "每日新词上限不能为空")
    @Min(value = 5, message = "每日新词上限不能小于 5")
    @Max(value = 100, message = "每日新词上限不能大于 100")
    private Integer dailyNewLimit;

    @NotNull(message = "每日复习上限不能为空")
    @Min(value = 10, message = "每日复习上限不能小于 10")
    @Max(value = 500, message = "每日复习上限不能大于 500")
    private Integer dailyReviewLimit;
}
