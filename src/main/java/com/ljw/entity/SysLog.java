package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志实体，对应表 {@code sys_log}（只增不改，故无 gmtModified）。
 *
 * <p>{@code detail} 写入前必须脱敏并截断至 1000 字符：
 * 密码、令牌、Authorization 头一律不得落库。</p>
 */
@Data
public class SysLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 操作人 ID，匿名操作为 null */
    private Long userId;

    /** 操作类型：LOGIN / BOOK_CREATE / USER_DISABLE / CACHE_EVICT 等 */
    private String action;

    /** 操作目标：类名#方法名 或 资源 ID */
    private String target;

    /** 来源 IP */
    private String ip;

    /** 结果摘要（耗时、错误信息），已脱敏且不超过 1000 字符 */
    private String detail;

    /** 操作时间 */
    private LocalDateTime gmtCreate;
}
