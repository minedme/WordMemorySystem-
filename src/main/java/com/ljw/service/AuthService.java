package com.ljw.service;

import com.ljw.dto.LoginCommand;
import com.ljw.vo.LoginVO;

/**
 * 认证服务：登录、登出。
 *
 * <p>登录含失败计数与锁定；登出把当前令牌的 {@code jti} 写入黑名单，
 * 黑名单 TTL 等于令牌剩余有效期。</p>
 */
public interface AuthService {

    /**
     * 登录。
     *
     * @throws com.ljw.common.exception.BusinessException 40102 用户名或密码错误；
     *                                                    42902 失败次数过多已锁定；40301 账号被禁用
     */
    LoginVO login(LoginCommand command);

    /**
     * 登出：当前令牌进入黑名单，立即失效。
     *
     * @param token 原始令牌（不含 Bearer 前缀）
     */
    void logout(String token);
}
