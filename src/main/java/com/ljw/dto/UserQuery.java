package com.ljw.dto;

import lombok.Data;

/**
 * 后台用户分页查询入参（{@code GET /api/users}，仅 ADMIN）。
 *
 * <p>{@code status} 保留为过滤条件：本期不提供"禁用/启用"接口，但历史数据或手工维护
 * 仍可能出现 {@code status=0} 的账号，后台需要能把它们筛出来。</p>
 */
@Data
public class UserQuery {

    /** 页码，从 1 开始 */
    private Integer page;

    /** 每页条数，null 按配置默认，超过上限 400 */
    private Integer size;

    /** 关键字，同时匹配 username 与 nickname */
    private String keyword;

    /** 角色过滤：ADMIN / USER，null/空 不限 */
    private String role;

    /** 状态过滤：1 启用 / 0 禁用，null 不限 */
    private Integer status;
}
