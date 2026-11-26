package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习卡片：单词信息 + 当前复习状态。
 *
 * <p>学习场景<b>必须给释义</b>（用户要看着单词回忆），测试场景才隐藏——
 * 所以这是两个 VO，不要复用同一个类再靠 boolean 开关。</p>
 */
@Data
@Builder
public class WordCardVO {

    /** 单词 ID */
    private Long id;

    /** 拼写 */
    private String spelling;

    /** 英式音标 */
    private String phoneticUk;

    /** 美式音标 */
    private String phoneticUs;

    /** 中文释义 */
    private String definition;

    /** 英文例句 */
    private String exampleEn;

    /** 例句翻译 */
    private String exampleCn;

    /** 当前状态：NEW / LEARNING / REVIEW / MASTERED；新词为 NEW */
    private String status;

    /** 状态中文描述 */
    private String statusDesc;

    /** 下次复习时间，新词为 null */
    private LocalDateTime nextReviewAt;
}
