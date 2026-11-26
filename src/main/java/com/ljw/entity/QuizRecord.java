package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 测试流水实体，对应表 {@code quiz_record}。
 *
 * <p><b>测试结果不参与 SM-2 调度</b>：写本表而不是 user_word_progress，
 * 否则会打乱复习间隔。</p>
 */
@Data
public class QuizRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 单词 ID */
    private Long wordId;

    /** 测试会话 ID */
    private String sessionId;

    /** 题型：EN_TO_CN / CN_TO_EN / SPELLING，取值见 {@code QuizType} */
    private String quizType;

    /** 用户答案（拼写题存原样） */
    private String userAnswer;

    /** 是否答对（列名 is_correct） */
    private Boolean isCorrect;

    /** 记录时间 */
    private LocalDateTime gmtCreate;
}
