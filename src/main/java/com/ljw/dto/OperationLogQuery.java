package com.ljw.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 操作日志分页查询入参（{@code GET /api/operation-logs}，仅 ADMIN）。
 *
 * <p>时间用 ISO 格式（{@code 2026-11-25T00:00:00}），区间是<b>左闭右开</b>：
 * {@code beginTime <= gmt_create < endTime}。这样"到 25 号为止"不会因为
 * {@code 23:59:59.999} 这种边界值漏掉最后一毫秒的日志。</p>
 */
@Data
public class OperationLogQuery {

    /** 页码，从 1 开始 */
    private Integer page;

    /** 每页条数，null 按配置默认，超过上限 400 */
    private Integer size;

    /** 动作精确匹配：LOGIN / CACHE_EVICT / BOOK_CREATE 等 */
    private String action;

    /** 操作人过滤 */
    private Long userId;

    /** 起始时间（含） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime beginTime;

    /** 结束时间（不含） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
