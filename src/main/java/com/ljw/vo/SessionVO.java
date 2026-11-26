package com.ljw.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学习会话出参。
 *
 * <p>额度用尽时 {@code cards} 为空、{@code sessionId} 为 null（不写 Redis）——
 * 用 200 + 空列表表达"今天学完了"，而不是 404，
 * 因为 404 在前端等同于"计划不存在"，会误触发引导创建流程。</p>
 */
@Data
@Builder
public class SessionVO {

    /**
     * 会话 ID，额度用尽时为 null。
     *
     * <p>全局序列化配置是 {@code non_null}（空值不输出），这里单独覆盖成 {@code ALWAYS}：
     * 前端需要一个明确的 {@code sessionId: null} 才能区分"今天学完了"和
     * "字段名改了/被裁掉了"，靠"字段缺失"表达业务状态太脆弱。</p>
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String sessionId;

    /** 会话类型：NEW / REVIEW */
    private String type;

    /** 类型中文描述 */
    private String typeDesc;

    /**
     * 词书 ID。无计划的复习会话没有词书，此时<b>显式为 null</b>。
     *
     * <p>同样覆盖 {@code non_null}：前端要能区分"这次复习不关联任何词书"
     * 和"接口改字段了"，所以 null 必须出现在 JSON 里。</p>
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private Long bookId;

    /** 词书名称，与 {@code bookId} 同为 null 或同时有值 */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String bookName;

    /** 今日已完成数（新词或复习，取决于 type） */
    private Integer todayCount;

    /** 每日上限（来自计划） */
    private Integer dailyLimit;

    /** 本次还能取的词数（已按额度截断） */
    private Integer remaining;

    /** 词卡列表，按取词顺序 */
    private List<WordCardVO> cards;

    /** 会话创建时间 */
    private LocalDateTime createdAt;
}
