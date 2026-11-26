package com.ljw.converter;

import com.ljw.entity.User;
import com.ljw.vo.UserVO;

/**
 * 用户对象转换：DO → VO。
 *
 * <p>【强制】转换集中在这里，禁止在 Controller 里手写 {@code setNickname(...)} 拼 VO：
 * 字段裁剪（剔除 password / tokenVersion / deleted）只在一处，漏改的风险归零。</p>
 */
public final class UserConverter {

    private UserConverter() {
    }

    public static UserVO toVO(User user) {
        if (user == null) {
            return null;
        }
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .role(user.getRole())
                .gmtCreate(user.getGmtCreate())
                .build();
    }
}
