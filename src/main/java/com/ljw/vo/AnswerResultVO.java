package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 提交答案后的结果，前端据此显示"下次复习 3 天后"与进度条。
 *
 * <p>{@code mastered} 是"本次刚刚变成已掌握"的标记，用于打庆祝动画；
 * 已经是 MASTERED 的词再答对，这个字段仍为 true（状态未变），
 * 前端若只想在首次掌握时提示，需自己按上一次状态判断——服务端不为此多存一份快照。</p>
 */
@Data
@Builder
public class AnswerResultVO {

    /** 单词 ID */
    private Long wordId;

    /** 本次质量分 */
    private Integer quality;

    /** 新的难度因子 */
    private BigDecimal easeFactor;

    /** 连续答对次数，答错归零 */
    private Integer repetitions;

    /** 新的复习间隔（天） */
    private Integer intervalDays;

    /** 下次复习时间 */
    private LocalDateTime nextReviewAt;

    /** 新状态 */
    private String status;

    /** 状态中文描述 */
    private String statusDesc;

    /** 是否已掌握 */
    private Boolean mastered;

    /** 今日已完成数（含本次） */
    private Integer todayCount;

    /** 每日上限 */
    private Integer dailyLimit;
}
