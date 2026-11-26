package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 单词实体，对应表 {@code word}。
 *
 * <p>{@code spelling} 全局唯一，是 CSV 导入 UPSERT 的去重键；
 * 同一单词可属于多个词书，关系记录在 word_book_item 中。</p>
 */
@Data
public class Word implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 拼写，全局唯一 */
    private String spelling;

    /** 英式音标 */
    private String phoneticUk;

    /** 美式音标 */
    private String phoneticUs;

    /** 中文释义，多个义项用中文分号分隔（TEXT，无默认值） */
    private String definition;

    /** 英文例句 */
    private String exampleEn;

    /** 例句翻译 */
    private String exampleCn;

    /** 逻辑删除：false 正常 / true 已删除（列名 is_deleted） */
    private Boolean isDeleted;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    /** 更新时间 */
    private LocalDateTime gmtModified;
}
