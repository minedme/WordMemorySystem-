package com.ljw.common.result;

import java.util.List;

/**
 * 分页响应体。
 *
 * <p>{@code page} 从 1 开始，{@code total} 是总条数（不是总页数），
 * {@code records} 是当前页数据。</p>
 *
 * <p>【强制】列表接口一律返回本结构，禁止返回裸数组，禁止提供"不分页"的旁路。</p>
 *
 * @param <T> 列表元素类型
 */
public class PageResult<T> {

    private final int page;
    private final int size;
    private final long total;
    private final List<T> records;

    private PageResult(int page, int size, long total, List<T> records) {
        this.page = page;
        this.size = size;
        this.total = total;
        this.records = records;
    }

    public static <T> PageResult<T> of(int page, int size, long total, List<T> records) {
        return new PageResult<>(page, size, total, records == null ? List.of() : records);
    }

    /** 空页（查询条件无命中时使用，避免各处手写空列表） */
    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(page, size, 0L, List.of());
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotal() {
        return total;
    }

    public List<T> getRecords() {
        return records;
    }
}
