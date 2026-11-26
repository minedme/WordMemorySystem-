package com.ljw.common.enums;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 用户角色。
 *
 * <p>存库为 {@code name()} 字符串；Spring Security 中的权限标识为
 * {@code ROLE_ + name()}，便于 {@code @PreAuthorize("hasRole('ADMIN')")} 直接使用。</p>
 */
public enum UserRole {

    /** 普通用户 */
    USER("普通用户"),
    /** 管理员 */
    ADMIN("管理员");

    private final String desc;

    UserRole(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }

    /** Spring Security 权限名：ROLE_ADMIN */
    public String authority() {
        return "ROLE_" + name();
    }

    public static UserRole of(String value) {
        for (UserRole v : values()) {
            if (v.name().equalsIgnoreCase(value)) {
                return v;
            }
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "非法的角色：" + value);
    }
}
