package com.ljw.dto;

import lombok.Data;

/**
 * 词书列表查询条件（{@code GET /api/word-books}）。
 *
 * <p>分页参数在此不做注解校验：{@code app.page.max-size} 是配置项，
 * 用 {@code @Max} 写死会和配置漂移，统一在 Service 里按配置校验并返回 400。</p>
 */
@Data
public class WordBookQuery {

    /** 页码，从 1 开始，null 按 1 处理 */
    private Integer page;

    /** 每页条数，null 按配置默认值处理，超过配置上限返回 400 */
    private Integer size;

    /** 分类精确匹配，null/空 表示不限 */
    private String category;

    /** 名称或简介关键字，null/空 表示不限 */
    private String keyword;
}
