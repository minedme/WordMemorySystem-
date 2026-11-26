package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 选择题选项。
 *
 * <p>{@code wordId} 是这个选项"属于哪个单词"，提交答案时回传它，
 * 服务端与题目正确答案的 wordId 比对——不比对文案，避免释义微调导致判分错。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizOptionVO {

    /** 选项对应的单词 ID */
    private Long wordId;

    /** 选项文案（释义或拼写） */
    private String text;
}
