package com.ljw.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 测试会话的服务端副本（序列化后存 Redis，TTL 2 小时）。
 *
 * <p>为什么不直接把 {@code QuizVO} 存进去：VO 里<b>不能有答案</b>，
 * 而判分需要答案。两者分开，避免哪天重构 VO 时把答案顺手漏给前端。</p>
 */
@Data
@NoArgsConstructor
public class QuizPayload {

    /** 服务端判分用的题目列表 */
    private List<Item> items;

    /** 单题：题干 + 选项 + 正确答案 */
    @Data
    @NoArgsConstructor
    public static class Item {

        /** 正确单词 ID */
        private Long wordId;

        /** 题型：EN_TO_CN / CN_TO_EN / SPELLING */
        private String quizType;

        /** 题干：英译中传拼写，中译英与拼写题传中文释义 */
        private String prompt;

        /** 选项（选择题才有，2-4 个） */
        private List<Option> options;

        /** 选择题的正确答案：正确选项对应的 wordId；拼写题为 null */
        private Long correctWordId;

        /** 正确答案文本：拼写题是拼写，选择题是正确释义/拼写，用于结果回显 */
        private String correctAnswer;
    }

    /** 选项：携带 wordId，便于"选择题比对 wordId"而不比对文案 */
    @Data
    @NoArgsConstructor
    public static class Option {

        private Long wordId;

        private String text;

        public Option(Long wordId, String text) {
            this.wordId = wordId;
            this.text = text;
        }
    }
}
