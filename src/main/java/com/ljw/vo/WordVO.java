package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 单词出参。
 *
 * <p>{@code sortNo} 只在"词书内单词分页"（{@code GET /api/word-books/{id}/words}）
 * 返回，全局检索时为 null——它是关联表的排序号，不属于单词本身。</p>
 *
 * <p>【强制】不要把 {@code word} 表整行直接返回：{@code isDeleted}、
 * {@code gmtModified} 这类字段对前端无意义，且暴露内部实现。</p>
 */
@Data
@Builder
public class WordVO {

    /** 单词 ID */
    private Long id;

    /** 拼写 */
    private String spelling;

    /** 英式音标 */
    private String phoneticUk;

    /** 美式音标 */
    private String phoneticUs;

    /** 中文释义，多义项用中文分号分隔 */
    private String definition;

    /** 英文例句 */
    private String exampleEn;

    /** 例句翻译 */
    private String exampleCn;

    /** 词书内排序号，仅词书单词列表返回 */
    private Integer sortNo;
}
