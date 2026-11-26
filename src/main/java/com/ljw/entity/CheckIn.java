package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日打卡实体，对应表 {@code check_in}。
 *
 * <p>{@code (user_id, check_date)} 唯一，是并发打卡的幂等保障：
 * 重复插入必然冲突，捕获后按"已打卡"返回，不报错。</p>
 */
@Data
public class CheckIn implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 打卡日期 */
    private LocalDate checkDate;

    /** 当日新学单词数 */
    private Integer newCount;

    /** 当日复习单词数 */
    private Integer reviewCount;

    /** 当日学习时长（秒） */
    private Integer durationSeconds;

    /** 首次打卡时间 */
    private LocalDateTime gmtCreate;
}
