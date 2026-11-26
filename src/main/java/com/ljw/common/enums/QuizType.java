package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 测试题型。
 *
 * <p>测试结果只写 {@code quiz_record}，<b>不参与 SM-2 调度</b>——
 * 测试是检验，不是学习，写进进度表会打乱复习节奏。</p>
 */
public enum QuizType {

    /** 英译中（选择题） */
    EN_TO_CN("英译中"),
    /** 中译英（选择题） */
    CN_TO_EN("中译英"),
    /** 拼写（填空） */
    SPELLING("拼写");

    private final String desc;

    QuizType(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    public static QuizType of(String value) {
        for (QuizType v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的题型：" + value);
    }
}
