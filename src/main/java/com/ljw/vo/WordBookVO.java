package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 词书出参，列表与详情共用同一结构。
 *
 * <p>不返回 {@code isDeleted} 这类内部标志；{@code wordCount} 是库里的冗余值，
 * 与 {@code word_book_item} 同事务维护，前端不要自己再算一遍。</p>
 *
 * <p>{@code createdByName} 只在详情接口填充——列表页为每条记录查一次用户
 * 就是典型 N+1。</p>
 *
 * <p><b>必须保留无参构造</b>：该对象会被序列化进 Redis 缓存，
 * 只有 {@code @Builder} 而没有无参构造时 Jackson 反序列化会抛
 * "no Creators, like default constructor, exist"，缓存退化成永远不命中。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordBookVO {

    /** 词书 ID（Long 统一序列化为字符串，防前端精度丢失） */
    private Long id;

    /** 词书名称 */
    private String name;

    /** 分类：CET4 / CET6 / KY / IELTS / TOEFL / GRE */
    private String category;

    /** 简介 */
    private String description;

    /** 封面地址 */
    private String cover;

    /** 单词总数（冗余字段，与关联表同事务维护） */
    private Integer wordCount;

    /** 是否公开：false 仅管理员可见 */
    private Boolean isPublic;

    /** 创建人 ID，0 表示系统内置 */
    private Long createdBy;

    /** 创建人昵称，仅详情接口返回 */
    private String createdByName;

    /** 创建时间 */
    private LocalDateTime gmtCreate;
}
