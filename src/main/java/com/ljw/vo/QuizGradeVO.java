package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 单题判分结果（接口 #27b）。
 *
 * <p>与 {@link QuizResultVO} 的区别：这份只针对一道题，且<b>带完整解析</b>——
 * 每个选项对应哪个单词、哪个释义、是不是正确项。前端据此在选项下方标出
 * "这个释义其实属于哪个词"，让错误选项也变成一次有效输入，而不是只亮个红叉。</p>
 *
 * <p>答案只在用户作答后随判分结果返回，出题响应（{@link QuizVO}）依旧不含答案。</p>
 */
@Data
@Builder
public class QuizGradeVO {

    /** 被考察的单词 ID */
    private Long wordId;

    /** 题型：EN_TO_CN / CN_TO_EN / SPELLING */
    private String quizType;

    /** 题干 */
    private String prompt;

    /** 用户答案（原样回显） */
    private String userAnswer;

    /** 是否答对 */
    private Boolean correct;

    /** 选择题正确选项的 wordId；拼写题为 null */
    private Long correctWordId;

    /** 正确答案文本：拼写题是拼写，选择题是正确释义/拼写 */
    private String correctAnswer;

    /** 选项解析，拼写题为 null */
    private List<OptionResult> options;

    /** 拼写题提示（音标/首字母/字母数/例句），选择题为 null */
    private List<QuizHintVO> hints;

    /** 单个选项的解析 */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OptionResult {

        /** 选项对应的单词 ID */
        private Long wordId;

        /** 选项文案（英译中为释义，中译英为拼写） */
        private String text;

        /** 该选项对应单词的拼写，用于"这个选项其实是谁" */
        private String spelling;

        /** 该选项对应单词的释义 */
        private String definition;

        /** 是否为正确项 */
        private Boolean correct;

        /** 用户是否选了这一项 */
        private Boolean chosen;
    }
}
