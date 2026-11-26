package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 单词掌握状态。
 *
 * <p>由 SM-2 计算结果推导，<b>不允许前端写入</b>：
 * {@code intervalDays >= 21 && repetitions >= 5} 判 MASTERED，
 * {@code repetitions <= 1} 为 LEARNING，其余 REVIEW。</p>
 */
public enum ProgressStatus {

    /** 未学（进度的初始态） */
    NEW("未学"),
    /** 学习初期 */
    LEARNING("学习中"),
    /** 复习中 */
    REVIEW("复习中"),
    /** 已掌握 */
    MASTERED("已掌握");

    private final String desc;

    ProgressStatus(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    public static ProgressStatus of(String value) {
        for (ProgressStatus v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的进度状态：" + value);
    }
}
