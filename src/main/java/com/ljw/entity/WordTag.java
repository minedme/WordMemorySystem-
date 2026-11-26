package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 单词标签实体，对应表 {@code word_tag}。
 *
 * <p>{@code (word_id, tag)} 唯一，用于按 cet4 / 考研 / 高频 等维度筛选；
 * 从表不做逻辑删除，删标签即物理删除。</p>
 */
@Data
public class WordTag implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 单词 ID */
    private Long wordId;

    /** 标签：cet4 / cet6 / 考研 / 高频 等 */
    private String tag;

    /** 创建时间 */
    private LocalDateTime gmtCreate;
}
