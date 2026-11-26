package com.ljw.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 批量加词入参（{@code POST /api/word-books/{id}/words}，仅 ADMIN）。
 *
 * <p>单次上限 500：与导入的批大小一致，避免一个请求塞进上万 ID 撑爆 SQL 包体。
 * 已关联的 ID 会被静默过滤，不报错——重复点击"加入"不该失败。</p>
 */
@Data
public class AddWordsCommand {

    @NotEmpty(message = "wordIds 不能为空")
    @Size(max = 500, message = "单次最多关联 500 个单词")
    private List<@NotNull(message = "wordId 不能为空") Long> wordIds;
}
