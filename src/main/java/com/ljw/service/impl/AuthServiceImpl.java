package com.ljw.service.impl;

import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.LoginUser;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.config.LoginProperties;
import com.ljw.converter.UserConverter;
import com.ljw.dto.LoginCommand;
import com.ljw.entity.User;
import com.ljw.mapper.UserMapper;
import com.ljw.security.JwtPayload;
import com.ljw.security.JwtTokenProvider;
import com.ljw.service.AuthService;
import com.ljw.vo.LoginVO;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * 认证实现。
 *
 * <p>Redis 在这里承担两件事：登录失败计数、令牌黑名单。两处的降级策略刻意不同：</p>
 * <ul>
 *   <li>失败计数：Redis 故障时<b>放行</b>（宁可暂时失去爆破防护，也不能让所有人登录不了）；</li>
 *   <li>令牌黑名单：Redis 故障时<b>报错</b>（假成功会让用户以为已登出，令牌却仍有效，属于安全问题）。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int ENABLED = 1;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final StringRedisTemplate redisTemplate;
    private final LoginProperties loginProperties;

    @Override
    public LoginVO login(LoginCommand command) {
        String username = command.getUsername().trim();
        assertNotLocked(username);

        User user = userMapper.selectByUsername(username);
        // 用户不存在与密码错误返回同一错误码，避免账号枚举
        if (user == null || !passwordEncoder.matches(command.getPassword(), user.getPassword())) {
            recordFailure(username);
            throw new BusinessException(ResultCode.PASSWORD_WRONG);
        }
        if (user.getStatus() == null || user.getStatus() != ENABLED) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用");
        }

        clearFailure(username);

        LoginUser loginUser = new LoginUser(
                user.getId(), user.getUsername(), user.getRole(), user.getTokenVersion());
        String token = jwtTokenProvider.create(loginUser);

        log.info("登录成功: userId={}, username={}", user.getId(), username);
        return LoginVO.builder()
                .token(token)
                .expiresIn(jwtTokenProvider.getExpireSeconds())
                .user(UserConverter.toVO(user))
                .build();
    }

    @Override
    public void logout(String token) {
        JwtPayload payload;
        try {
            payload = jwtTokenProvider.parse(token);
        } catch (JwtException | IllegalArgumentException ex) {
            // 令牌本身已失效，登出目标已达成，按幂等处理
            log.debug("登出时令牌不可解析，忽略: {}", ex.getMessage());
            return;
        }

        long remainingSeconds = Duration.between(Instant.now(), payload.expiresAt()).getSeconds();
        if (remainingSeconds <= 0) {
            return;
        }

        try {
            redisTemplate.opsForValue().set(
                    RedisKeys.authBlacklist(payload.jti()), "1", Duration.ofSeconds(remainingSeconds));
        } catch (RuntimeException ex) {
            log.error("登出失败：Redis 不可用，无法写入令牌黑名单", ex);
            throw new BusinessException(ResultCode.SERVICE_UNAVAILABLE, "登出失败，请稍后重试");
        }
        log.info("登出成功: userId={}", payload.user().getUserId());
    }

    /** 锁定期内即使密码正确也拒绝，否则爆破防护形同虚设 */
    private void assertNotLocked(String username) {
        try {
            String value = redisTemplate.opsForValue().get(RedisKeys.loginFail(username));
            if (value != null && Integer.parseInt(value) >= loginProperties.getFailThreshold()) {
                throw new BusinessException(ResultCode.ACCOUNT_LOCKED,
                        "登录失败 " + loginProperties.getFailThreshold() + " 次，请 "
                                + loginProperties.getLockMinutes() + " 分钟后再试");
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("Redis 不可用，跳过登录锁定校验: {}", ex.getMessage());
        }
    }

    private void recordFailure(String username) {
        String key = RedisKeys.loginFail(username);
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                // 首次失败才设置过期，避免每次失败都续期导致窗口永不结束
                redisTemplate.expire(key, Duration.ofMinutes(loginProperties.getLockMinutes()));
            }
        } catch (RuntimeException ex) {
            log.warn("Redis 不可用，跳过登录失败计数: {}", ex.getMessage());
        }
    }

    private void clearFailure(String username) {
        try {
            redisTemplate.delete(RedisKeys.loginFail(username));
        } catch (RuntimeException ex) {
            log.warn("Redis 不可用，跳过登录失败计数清零: {}", ex.getMessage());
        }
    }
}
