package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 学习计划状态。
 *
 * <p>同一用户同时只允许 1 个 {@code ACTIVE} 计划，由 Service 在事务内保证
 * （先结束旧的、再插入新的），数据库不建唯一索引。</p>
 */
public enum StudyPlanStatus {

    /** 进行中 */
    ACTIVE("进行中"),
    /** 已结束 */
    FINISHED("已结束");

    private final String desc;

    StudyPlanStatus(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    public static StudyPlanStatus of(String value) {
        for (StudyPlanStatus v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的计划状态：" + value);
    }
}
