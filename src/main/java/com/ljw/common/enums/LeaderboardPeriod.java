package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 排行榜维度。
 *
 * <p>周榜按 ISO 周（如 2026-W48），月榜按 yyyy-MM，总榜永久。
 * 三者共用同一份 ZSet 计分逻辑，仅 Key 不同。</p>
 */
public enum LeaderboardPeriod {

    /** 周榜 */
    WEEK("周榜"),
    /** 月榜 */
    MONTH("月榜"),
    /** 总榜 */
    ALL("总榜");

    private final String desc;

    LeaderboardPeriod(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    public static LeaderboardPeriod of(String value) {
        for (LeaderboardPeriod v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的排行维度：" + value);
    }
}
