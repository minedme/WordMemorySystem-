package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 词书-单词关联实体，对应表 {@code word_book_item}。
 *
 * <p>{@code (book_id, word_id)} 唯一，既做去重也做并发防重插：
 * 批量加词时先过滤已存在的 word_id，冲突由唯一索引兜底。</p>
 */
@Data
public class WordBookItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 词书 ID */
    private Long bookId;

    /** 单词 ID */
    private Long wordId;

    /** 词书内排序号，越小越靠前；追加时取当前最大值 +1 */
    private Integer sortNo;

    /** 创建时间 */
    private LocalDateTime gmtCreate;
}
