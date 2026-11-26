package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 生词本来源。
 *
 * <p>{@code FORGOTTEN} 由提交答案时 {@code quality < 3} 自动写入，{@code MANUAL} 由用户主动收藏。</p>
 *
 * <p>插入一律走 {@code INSERT IGNORE}：已存在的词<b>保留原有来源</b>，
 * 手动收藏过、后来答错，来源仍是手动收藏——来源记录的是"这个词怎么进来的"，不是最后一次动作。</p>
 */
public enum NotebookSource {

    /** 手动收藏 */
    MANUAL("手动收藏"),
    /** 答错自动收录 */
    FORGOTTEN("答错收录");

    private final String desc;

    NotebookSource(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    public static NotebookSource of(String value) {
        for (NotebookSource v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的生词本来源：" + value);
    }
}
