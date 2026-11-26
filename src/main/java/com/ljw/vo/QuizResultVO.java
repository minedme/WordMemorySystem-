package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 测试判分结果。
 *
 * <p>一次性返回全部明细：测试是"交卷看分"的场景，逐题回结果反而要多维护一个
 * "已答到第几题"的状态。</p>
 */
@Data
@Builder
public class QuizResultVO {

    /** 测试会话 ID */
    private String sessionId;

    /** 总题数（以会话内题目为准，未作答的算错） */
    private Integer total;

    /** 答对题数 */
    private Integer correct;

    /** 正确率百分比，0-100，四舍五入 */
    private Integer accuracy;

    /** 逐题明细 */
    private List<Item> details;

    /** 单题判分明细 */
    @Data
    @Builder
    public static class Item {

        /** 单词 ID */
        private Long wordId;

        /** 用户答案（原样回显） */
        private String userAnswer;

        /** 是否正确 */
        private Boolean correct;

        /** 正确答案（拼写或释义），用于结果页纠错 */
        private String correctAnswer;
    }
}
