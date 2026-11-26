package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 导入任务状态。
 *
 * <p>{@code PARTIAL} 表示部分行成功：坏行不影响整体入库，但必须把失败原因
 * （最多 3 条）带回进度里，否则用户无法定位问题。</p>
 */
public enum ImportStatus {

    /** 已受理，排队中 */
    QUEUED("排队中"),
    /** 执行中 */
    RUNNING("导入中"),
    /** 全部成功 */
    SUCCESS("导入成功"),
    /** 部分成功 */
    PARTIAL("部分成功"),
    /** 失败 */
    FAILED("导入失败");

    private final String desc;

    ImportStatus(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    /** 是否终态：前端轮询到这三种状态即停止 */
    public boolean isFinished() {
        return this == SUCCESS || this == PARTIAL || this == FAILED;
    }

    public static ImportStatus of(String value) {
        for (ImportStatus v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的导入状态：" + value);
    }
}
