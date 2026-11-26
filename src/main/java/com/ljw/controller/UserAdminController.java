package com.ljw.controller;

import com.ljw.common.result.PageResult;
import com.ljw.common.result.Result;
import com.ljw.dto.UserQuery;
import com.ljw.service.UserAdminService;
import com.ljw.vo.UserAdminVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台用户管理（#40）。
 *
 * <p>本期只做检索。{@code PATCH /api/users/{id}}（禁用/启用）<b>不实现</b>：
 * 它需要处理"不能禁用自己""不能禁用最后一个管理员"这两类自锁场景，
 * 在没有明确产品需求前引入，风险大于收益。</p>
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;

    /** 用户列表：关键字匹配 username/nickname，支持角色与状态过滤 */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<UserAdminVO>> list(UserQuery query) {
        return Result.ok(userAdminService.list(query));
    }
}
