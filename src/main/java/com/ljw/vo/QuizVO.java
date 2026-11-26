package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 测试会话出参。
 *
 * <p><b>不含任何答案</b>：判分所需的正确答案存在 Redis 的服务端副本里
 * （{@code QuizPayload}），响应只给题干和选项。选项带 {@code wordId}，
 * 提交时回传所选选项的 {@code wordId}，服务端按 ID 比对而不是比文案——
 * 释义文案换个措辞就会让判分全错。</p>
 */
@Data
@Builder
public class QuizVO {

    /** 测试会话 ID */
    private String sessionId;

    /** 题型 */
    private String type;

    /** 题型中文描述 */
    private String typeDesc;

    /** 词书 ID */
    private Long bookId;

    /** 题目列表 */
    private List<QuizQuestionVO> questions;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
