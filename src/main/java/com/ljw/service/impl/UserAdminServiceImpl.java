package com.ljw.service.impl;

import com.github.pagehelper.PageHelper;
import com.ljw.common.enums.UserRole;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.common.result.PageResult;
import com.ljw.dto.UserQuery;
import com.ljw.entity.User;
import com.ljw.mapper.UserMapper;
import com.ljw.service.UserAdminService;
import com.ljw.util.PageUtils;
import com.ljw.vo.UserAdminVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 后台用户检索实现。
 *
 * <p>列表<b>不查 password</b>：SQL 里就没选这一列。少一列就少一个泄漏面，
 * 也避免"随手返回整个实体"的习惯。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAdminServiceImpl implements UserAdminService {

    private final UserMapper userMapper;
    private final PageUtils pageUtils;

    @Override
    public PageResult<UserAdminVO> list(UserQuery query) {
        int page = pageUtils.resolvePage(query.getPage());
        int size = pageUtils.resolveSize(query.getSize());

        // 非法角色值直接 400，而不是"过滤不到数据"这种静默结果
        String role = trimToNull(query.getRole());
        if (role != null) {
            role = UserRole.of(role).name();
        }
        Integer status = query.getStatus();
        if (status != null && status != 0 && status != 1) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "status 只能是 0 或 1");
        }

        PageHelper.startPage(page, size);
        List<User> rows = userMapper.selectPage(trimToNull(query.getKeyword()), role, status);
        return pageUtils.of(page, size, rows, this::toVO);
    }

    private UserAdminVO toVO(User user) {
        return UserAdminVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .role(user.getRole())
                .roleDesc(describeRole(user.getRole()))
                .status(user.getStatus())
                .statusDesc(user.getStatus() != null && user.getStatus() == 1 ? "正常" : "已禁用")
                .gmtCreate(user.getGmtCreate())
                .build();
    }

    private String describeRole(String role) {
        try {
            return UserRole.of(role).getDesc();
        } catch (BusinessException ex) {
            // 历史脏数据不该让整个列表 500
            return role;
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
