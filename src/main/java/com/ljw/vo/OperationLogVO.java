package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志条目（{@code GET /api/operation-logs}）。
 *
 * <p>{@code nickname} 由 SQL 左连接 {@code sys_user} 带出来，一次查询取全；
 * 账号已物理删除时返回 null，前端显示"已注销用户"即可。</p>
 */
@Data
@Builder
public class OperationLogVO {

    /** 日志 ID */
    private Long id;

    /** 操作人 ID，匿名操作为 null */
    private Long userId;

    /** 操作人昵称 */
    private String nickname;

    /** 动作类型，如 LOGIN / CACHE_EVICT */
    private String action;

    /** 操作目标 */
    private String target;

    /** 来源 IP */
    private String ip;

    /** 结果摘要（已脱敏、已截断） */
    private String detail;

    /** 操作时间 */
    private LocalDateTime gmtCreate;
}
