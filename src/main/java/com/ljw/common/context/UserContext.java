package com.ljw.common.context;

import com.ljw.common.enums.UserRole;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;

/**
 * 当前登录用户的线程上下文。
 *
 * <p>由 {@code JwtAuthenticationFilter} 在请求进入时写入，业务层通过
 * {@link #requireUserId()} 取用户 ID——<b>永远不信任前端传入的 userId</b>。</p>
 *
 * <p>【强制】过滤器必须在 finally 中调用 {@link #clear()}：
 * Tomcat 线程池会复用线程，不清理会把上一个请求的用户带到下一个请求。</p>
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    /** 未登录时返回 null，仅供日志、可选鉴权场景使用 */
    public static LoginUser get() {
        return HOLDER.get();
    }

    /** 未登录时返回 null */
    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    /** 取当前用户 ID，未登录直接抛 401 */
    public static Long requireUserId() {
        LoginUser user = HOLDER.get();
        if (user == null || user.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user.getUserId();
    }

    /** 当前角色，未登录返回 null */
    public static String getRole() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getRole();
    }

    public static boolean isAdmin() {
        return UserRole.ADMIN.name().equals(getRole());
    }

    public static void clear() {
        HOLDER.remove();
    }
}
