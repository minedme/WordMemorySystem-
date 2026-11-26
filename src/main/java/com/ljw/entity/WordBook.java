package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 词书实体，对应表 {@code word_book}。
 *
 * <p>{@code wordCount} 是冗余字段而非派生计算列：任何关联（word_book_item）变更
 * 都必须在同一事务内重算回写并删除词书缓存，否则详情页数字会漂移。</p>
 */
@Data
public class WordBook implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 词书名称，全局唯一 */
    private String name;

    /** 分类：CET4 / CET6 / KY / IELTS / TOEFL / GRE */
    private String category;

    /** 简介，纯文本存储，前端转义展示 */
    private String description;

    /** 封面地址 */
    private String cover;

    /** 冗余单词数，与 word_book_item 同事务维护 */
    private Integer wordCount;

    /** 是否公开（列名 is_public） */
    private Boolean isPublic;

    /** 逻辑删除：false 正常 / true 已删除（列名 is_deleted） */
    private Boolean isDeleted;

    /** 创建人 ID，0 表示系统内置 */
    private Long createdBy;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    /** 更新时间 */
    private LocalDateTime gmtModified;
}
