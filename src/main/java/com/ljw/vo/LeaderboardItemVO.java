package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 排行榜条目。
 *
 * <p><b>不返回 userId、username</b>：榜单是公开可见的，暴露 ID 等于给出"批量爬取用户"的入口。
 * {@code rank} 本身就是条目的唯一标识——前端要做"点用户看主页"这类功能时，
 * 需求方必须先想清楚隐私边界，而不是顺手拿 ID 拼 URL。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardItemVO {

    /** 名次，从 1 开始（并列时按 Redis 的字典序给不同名次） */
    private Integer rank;

    /** 昵称；账号已注销时返回"已注销用户" */
    private String nickname;

    /** 头像 URL，可能为空 */
    private String avatar;

    /** 学习量（提交答案次数） */
    private Integer score;

    /** 是否是当前登录用户，前端据此高亮 */
    private Boolean isMe;
}
