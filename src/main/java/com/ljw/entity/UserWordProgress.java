package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户单词进度实体，对应表 {@code user_word_progress}（SM-2 调度核心）。
 *
 * <p>本表是系统唯一强一致的业务表：写路径必须使用 {@code (user_id, word_id)}
 * 的原子 UPSERT，禁止"先查后插"——并发窗口会造成重复行或进度丢失。</p>
 *
 * <p>{@code easeFactor} 必须用 {@link BigDecimal}，禁止 double（比较要用 compareTo）。</p>
 */
@Data
public class UserWordProgress implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 单词 ID */
    private Long wordId;

    /** 所属词书 ID（进度按"用户+单词"唯一，与词书无关） */
    private Long bookId;

    /** 难度因子 EF，下限 1.30，上限 5.00，保留 2 位小数 */
    private BigDecimal easeFactor;

    /** 当前复习间隔（天） */
    private Integer intervalDays;

    /** 连续答对次数，答错归零 */
    private Integer repetitions;

    /** 遗忘次数（quality < 3 的累计） */
    private Integer lapses;

    /** 状态：NEW / LEARNING / REVIEW / MASTERED，取值见 {@code ProgressStatus} */
    private String status;

    /** 下次复习时间，复习队列 ZSet 的 score 来源 */
    private LocalDateTime nextReviewAt;

    /** 最近一次复习时间，从未复习为 null */
    private LocalDateTime lastReviewAt;

    /** 累计答对次数 */
    private Integer correctCount;

    /** 累计答错次数 */
    private Integer wrongCount;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    /** 更新时间 */
    private LocalDateTime gmtModified;
}
