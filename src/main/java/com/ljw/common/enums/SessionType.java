package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 学习会话类型。
 *
 * <p>{@code NEW} 取未学新词，{@code REVIEW} 取到期复习词，{@code RANDOM} 从当前词书随机抽词；
 * 三者走同一条提交答案链路，只是取词来源与流水里的 {@code action} 不同。</p>
 *
 * <p>{@code RANDOM} 是"加练"：不占每日新词额度，抽到的词可能已学过，
 * 用来在固定计划之外多刷几轮。</p>
 */
public enum SessionType {

    /** 新词学习 */
    NEW("新词学习"),
    /** 复习 */
    REVIEW("复习"),
    /** 随机学习（从当前词书随机抽词，不占每日新词额度） */
    RANDOM("随机学习");

    private final String desc;

    SessionType(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    /** 解析失败直接 400，不返回 null（避免调用方漏判空导致 NPE） */
    public static SessionType of(String value) {
        for (SessionType v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的会话类型：" + value);
    }
}
