package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 单道测试题。
 *
 * <p>{@code prompt} 的含义随题型变化：英译中传拼写、中译英与拼写题传中文释义。
 * 拼写题 {@code options} 为空列表——前端据此切换成输入框。</p>
 *
 * <p>{@code hints} 只有拼写题才有：音标、首字母、字母数、例句。这些是"辅助线索"，
 * 不含完整答案，随出题一起下发；正确答案本身仍然只在判分接口里返回。</p>
 */
@Data
@Builder
public class QuizQuestionVO {

    /** 题号，从 1 开始，用于结果页对应 */
    private Integer index;

    /** 被考察的单词 ID */
    private Long wordId;

    /** 题型 */
    private String quizType;

    /** 题干 */
    private String prompt;

    /** 选项，拼写题为空 */
    private List<QuizOptionVO> options;

    /** 拼写题提示（音标/首字母/字母数/例句），选择题为 null */
    private List<QuizHintVO> hints;
}
