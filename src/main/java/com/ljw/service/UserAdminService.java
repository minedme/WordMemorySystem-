package com.ljw.service;

import com.ljw.common.result.PageResult;
import com.ljw.dto.UserQuery;
import com.ljw.vo.UserAdminVO;

/**
 * 后台用户服务。
 *
 * <p>本期只提供<b>检索</b>：禁用/启用、重置密码、改角色都不做。
 * 这是一个刻意的取舍——"禁用自己"和"降级最后一个管理员"这两类自锁场景
 * 需要额外的保护逻辑和更完整的权限模型，在没有明确需求前不引入。</p>
 */
public interface UserAdminService {

    /** 分页检索用户，关键字同时匹配 username 与 nickname */
    PageResult<UserAdminVO> list(UserQuery query);
}
