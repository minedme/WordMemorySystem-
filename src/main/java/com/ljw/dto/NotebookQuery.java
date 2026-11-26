package com.ljw.dto;

import lombok.Data;

/**
 * 生词本分页查询入参（{@code GET /api/users/me/notebook}）。
 *
 * <p>分页参数不在此做注解校验：{@code max-size} 是配置项，写死 {@code @Max} 会和配置漂移，
 * 统一在 Service 里按配置校验（与词书列表一致）。</p>
 */
@Data
public class NotebookQuery {

    /** 页码，从 1 开始，null 按 1 处理 */
    private Integer page;

    /** 每页条数，null 按配置默认值，超过配置上限返回 400 */
    private Integer size;

    /** 拼写或释义关键字，null/空 表示不限 */
    private String keyword;

    /** 来源过滤：MANUAL / FORGOTTEN，null/空 表示全部 */
    private String source;
}
