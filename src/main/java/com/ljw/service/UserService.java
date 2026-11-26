package com.ljw.service;

import com.ljw.dto.ChangePasswordCommand;
import com.ljw.dto.RegisterCommand;
import com.ljw.dto.UpdateProfileCommand;
import com.ljw.vo.UserVO;

/**
 * 用户服务：注册、资料查询与修改、改密。
 */
public interface UserService {

    /**
     * 注册。
     *
     * @return 新用户 ID
     * @throws com.ljw.common.exception.BusinessException 40901 用户名已被占用
     */
    Long register(RegisterCommand command);

    /** 查询用户资料，不存在抛 404 */
    UserVO getProfile(Long userId);

    /** 修改昵称与头像，返回更新后的资料 */
    UserVO updateProfile(Long userId, UpdateProfileCommand command);

    /**
     * 修改密码：校验原密码 → 更新密文 → 令牌版本 +1（该用户全部令牌失效）。
     *
     * @throws com.ljw.common.exception.BusinessException 40001 原密码不正确
     */
    void changePassword(Long userId, ChangePasswordCommand command);
}
