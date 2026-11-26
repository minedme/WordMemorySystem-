package com.ljw.service.impl;

import com.ljw.common.enums.UserRole;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.converter.UserConverter;
import com.ljw.dto.ChangePasswordCommand;
import com.ljw.dto.RegisterCommand;
import com.ljw.dto.UpdateProfileCommand;
import com.ljw.entity.User;
import com.ljw.mapper.UserMapper;
import com.ljw.security.TokenVersionCache;
import com.ljw.service.UserService;
import com.ljw.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户实现。
 *
 * <p>注册与改密都涉及"多张表/多步写"，必须在一个事务里：
 * 改密若只改了密码而没把 token_version 加一，旧令牌就能继续用，
 * 等于"改密不生效"。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_AVATAR = "/avatar/default.png";
    private static final int ENABLED = 1;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenVersionCache tokenVersionCache;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterCommand command) {
        String username = command.getUsername().trim();
        if (userMapper.selectByUsername(username) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已被占用");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(command.getPassword()));
        user.setNickname(hasText(command.getNickname()) ? command.getNickname().trim() : username);
        user.setAvatar(DEFAULT_AVATAR);
        user.setRole(UserRole.USER.name());
        user.setStatus(ENABLED);

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            // 并发注册同一用户名，唯一索引兜底
            throw new BusinessException(ResultCode.CONFLICT, "用户名已被占用");
        }
        log.info("注册成功: userId={}, username={}", user.getId(), username);
        return user.getId();
    }

    @Override
    public UserVO getProfile(Long userId) {
        return UserConverter.toVO(requireUser(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(Long userId, UpdateProfileCommand command) {
        User current = requireUser(userId);
        String nickname = hasText(command.getNickname()) ? command.getNickname().trim() : current.getNickname();
        String avatar = hasText(command.getAvatar()) ? command.getAvatar().trim() : current.getAvatar();

        userMapper.updateProfile(userId, nickname, avatar);
        return UserConverter.toVO(requireUser(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordCommand command) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(command.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "原密码不正确");
        }
        if (command.getOldPassword().equals(command.getNewPassword())) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "新密码不能与原密码相同");
        }

        userMapper.updatePassword(userId, passwordEncoder.encode(command.getNewPassword()));
        // 令牌版本 +1：该用户所有历史令牌立即失效（当前这枚也失效，前端需重新登录）
        userMapper.increaseTokenVersion(userId);
        tokenVersionCache.evict(userId);
        log.info("修改密码成功，已吊销全部令牌: userId={}", userId);
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
