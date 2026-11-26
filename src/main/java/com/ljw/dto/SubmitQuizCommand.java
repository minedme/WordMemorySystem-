package com.ljw.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 提交测试答案入参（{@code POST /api/quiz-sessions/{id}/answers}）。
 *
 * <p>一次性提交整份答案：测试是"做完再看结果"的场景，逐题提交会多出 N 次往返，
 * 也让"总分"变成需要累加的状态。</p>
 */
@Data
public class SubmitQuizCommand {

    @NotEmpty(message = "answers 不能为空")
    @Size(max = 50, message = "单次最多提交 50 题")
    private List<@Valid AnswerItem> answers;

    /** 单题答案：选择题传所选选项的 wordId（字符串），拼写题传拼写原文 */
    @Data
    public static class AnswerItem {

        @NotNull(message = "wordId 不能为空")
        private Long wordId;

        @NotNull(message = "答案不能为空")
        @Size(max = 200, message = "答案不能超过 200 个字符")
        private String answer;
    }
}
