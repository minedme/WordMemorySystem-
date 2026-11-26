package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户实体，对应表 {@code sys_user}。
 *
 * <p>字段与表列一一对应，不承载业务计算属性（"是否在线"这类派生字段一律放 VO）。</p>
 *
 * <p>布尔列 {@code is_deleted} 与属性 {@code isDeleted} 一一对应，
 * 依赖 {@code map-underscore-to-camel-case} 即可自动映射，
 * 不要求每个 resultMap 逐列声明（漏写会变成静默 null，这类失败最难查）。</p>
 */
@Data
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 登录名，4-20 位字母/数字/下划线，唯一 */
    private String username;

    /** BCrypt 密文。禁止出现在任何 VO 中 */
    private String password;

    /** 昵称，为空时前端回落展示 username */
    private String nickname;

    /** 头像地址 */
    private String avatar;

    /** 角色：USER / ADMIN，取值见 {@code UserRole} */
    private String role;

    /** 状态：1 启用 / 0 禁用 */
    private Integer status;

    /** 令牌版本号：禁用或改密时 +1，使该用户全部历史 JWT 立即失效 */
    private Integer tokenVersion;

    /** 逻辑删除：false 正常 / true 已删除 */
    private Boolean isDeleted;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    /** 更新时间 */
    private LocalDateTime gmtModified;
}
