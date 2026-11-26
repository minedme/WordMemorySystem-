package com.ljw.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 提交学习答案入参（{@code POST /api/study-sessions/{id}/answers}）。
 *
 * <p>{@code wordId} 必须属于该会话，服务端校验；{@code quality} 是 SM-2 的质量分，
 * 与前端按钮一一对应（0 完全忘记 / 1 想不起来 / 3 勉强想起 / 4 正确但犹豫 / 5 轻松）。</p>
 */
@Data
public class SubmitAnswerCommand {

    @NotNull(message = "wordId 不能为空")
    private Long wordId;

    @NotNull(message = "质量分不能为空")
    @Min(value = 0, message = "质量分不能小于 0")
    @Max(value = 5, message = "质量分不能大于 5")
    private Integer quality;

    /** 答题耗时（毫秒），仅用于流水分析与耗时统计，可空 */
    @Min(value = 0, message = "耗时不能为负")
    private Integer durationMs;
}
