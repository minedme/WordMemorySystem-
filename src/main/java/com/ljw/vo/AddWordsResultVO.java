package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 批量加词结果（{@code POST /api/word-books/{id}/words} 的响应体）。
 *
 * <p>分开返回"加进去几个"和"跳过几个"：跳过的原因包括已关联、单词不存在，
 * 前端据此提示"本次新增 120 个，80 个已存在"。</p>
 */
@Data
@Builder
public class AddWordsResultVO {

    /** 实际新增关联数 */
    private int added;

    /** 被跳过的数量（已关联或不存在的 wordId） */
    private int skipped;

    /** 提交总数（去重后） */
    private int total;

    /** 词书当前单词总数，前端直接刷新角标 */
    private int wordCount;
}
