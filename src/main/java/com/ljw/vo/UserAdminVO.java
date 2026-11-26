package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 后台用户列表条目（{@code GET /api/users}，仅 ADMIN）。
 *
 * <p>与个人资料用的 {@link UserVO} 分开：后台需要看到 {@code role}/{@code status}，
 * 而"我的资料"接口不该把这些管理字段暴露给普通用户——一个 VO 服务两种场景，
 * 早晚会出现"普通用户也能看到自己的 status"这种既无用又容易误解的字段。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAdminVO {

    /** 用户 ID（Long，由 JacksonConfig 序列化为字符串） */
    private Long id;

    /** 登录名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 头像 */
    private String avatar;

    /** 角色：ADMIN / USER */
    private String role;

    /** 角色中文描述 */
    private String roleDesc;

    /** 状态：1 启用 / 0 禁用 */
    private Integer status;

    /** 状态中文描述 */
    private String statusDesc;

    /** 注册时间 */
    private LocalDateTime gmtCreate;
}
