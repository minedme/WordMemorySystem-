package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学习流水实体，对应表 {@code study_record}。
 *
 * <p>只增不改，是统计、趋势、连续打卡判断的唯一事实来源。
 * 允许同一 {@code (session_id, word_id)} 出现多条（重答），用于分析耗时与犹豫程度。</p>
 *
 * <p><b>映射</b>：列 {@code is_correct} 与属性 {@code isCorrect} 一一对应，自动映射即可。</p>
 */
@Data
public class StudyRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 单词 ID */
    private Long wordId;

    /** 学习会话 ID */
    private String sessionId;

    /** 动作：NEW 新词学习 / REVIEW 复习，取值见 {@code SessionType} */
    private String action;

    /** 质量分 0-5 */
    private Integer quality;

    /** 是否答对：quality >= 3 为 true（列名 is_correct） */
    private Boolean isCorrect;

    /** 答题耗时（毫秒） */
    private Integer durationMs;

    /** 记录时间 */
    private LocalDateTime gmtCreate;
}
