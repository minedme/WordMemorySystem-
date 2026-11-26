package com.ljw.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 生词本实体，对应表 {@code notebook}。
 *
 * <p>{@code (user_id, word_id)} 唯一：重复收藏视为成功（捕获冲突后不报 409），
 * 移除不存在的记录也返回成功，保证两个方向的幂等。</p>
 */
@Data
public class Notebook implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 单词 ID */
    private Long wordId;

    /** 来源：MANUAL 手动收藏 / FORGOTTEN 答错自动收录，取值见 {@code NotebookSource} */
    private String source;

    /** 加入时间 */
    private LocalDateTime gmtCreate;
}
