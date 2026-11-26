package com.ljw.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 单题判分入参（{@code POST /api/quiz-sessions/{sessionId}/gradings}）。
 *
 * <p>逐题判分与交卷是两件事：判分只读会话、不落流水，回答"这题我对了吗"；
 * 交卷才批量写 {@code quiz_record} 并返回整份成绩。拆开是为了让前端能在
 * 点下选项的瞬间给出反馈，而不必把整份试卷做完。</p>
 */
@Data
public class GradeQuizCommand {

    /** 题目对应的单词 ID，必须属于该会话 */
    @NotNull(message = "wordId 不能为空")
    private Long wordId;

    /**
     * 用户答案：选择题传所选选项的 wordId 字符串，拼写题传拼写原文。
     *
     * <p>允许空串——空答案就是答错，不必让前端为"跳过"再走一条分支。</p>
     */
    @NotNull(message = "答案不能为空")
    @Size(max = 200, message = "答案不能超过 200 个字符")
    private String answer;
}
