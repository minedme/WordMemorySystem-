package com.ljw.dto;

import lombok.Data;

/**
 * 单词检索条件（{@code GET /api/words}，仅 ADMIN）。
 *
 * <p>{@code keyword} 同时匹配拼写前缀与释义包含：拼写走索引前缀扫描，
 * 释义是 TEXT 只能全表过滤，因此该接口仅管理员可见，不对外开放。</p>
 */
@Data
public class WordQuery {

    /** 页码，从 1 开始 */
    private Integer page;

    /** 每页条数，null 按配置默认值，超上限返回 400 */
    private Integer size;

    /** 关键字：拼写前缀或释义包含，null/空 表示不过滤 */
    private String keyword;
}
