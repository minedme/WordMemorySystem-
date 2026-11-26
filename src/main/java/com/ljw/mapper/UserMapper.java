package com.ljw.mapper;

import com.ljw.entity.User;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户表数据访问，SQL 见 {@code resources/mapper/user/UserMapper.xml}。
 *
 * <p>【强制】所有查询必须带 {@code is_deleted = 0}，否则已删除用户会被登录或统计到；
 * 写操作一律参数绑定，禁止字符串拼接。</p>
 */
public interface UserMapper {

    /** 按主键查（仅未删除），过滤器校验令牌版本时用 */
    User selectById(@Param("id") Long id);

    /**
     * 按主键查并加行锁（{@code SELECT ... FOR UPDATE}）。
     *
     * <p>用户维度存在"同一用户只能有一个 ACTIVE 学习计划"这类跨表约束，
     * 数据库没有唯一索引兜底（要兼容多条 FINISHED 历史），只能靠这里的行锁串行化。</p>
     */
    User lockById(@Param("id") Long id);

    /** 按登录名查（仅未删除），登录与注册查重时用 */
    User selectByUsername(@Param("username") String username);

    /** 新增用户，回填自增主键 */
    int insert(User user);

    /** 更新昵称与头像 */
    int updateProfile(@Param("id") Long id,
                      @Param("nickname") String nickname,
                      @Param("avatar") String avatar);

    /** 更新密码密文 */
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /** 令牌版本 +1，用于禁用用户 / 改密后使其全部历史令牌失效 */
    int increaseTokenVersion(@Param("id") Long id);

    /** 按 ID 批量查（排行榜、日志等场景，一次 IN 查完） */
    List<User> selectByIds(@Param("ids") List<Long> ids);

    /**
     * 后台用户分页查询（不含 password）。
     *
     * @param keyword 同时匹配 username 与 nickname，null/空 表示不限
     * @param role    ADMIN / USER，null/空 表示不限
     * @param status  1 启用 / 0 禁用，null 表示不限
     */
    List<User> selectPage(@Param("keyword") String keyword,
                          @Param("role") String role,
                          @Param("status") Integer status);
}
