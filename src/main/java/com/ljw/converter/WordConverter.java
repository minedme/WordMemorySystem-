package com.ljw.converter;

import com.ljw.entity.Word;
import com.ljw.vo.WordVO;

import java.util.List;

/**
 * 单词 DO → VO 转换。
 *
 * <p>【强制】不把 DO 直接返回前端：{@code isDeleted}、{@code gmtCreate}
 * 这类内部字段一旦出现在契约里，后面想下线就得走版本兼容。</p>
 */
public final class WordConverter {

    private WordConverter() {
    }

    public static WordVO toVO(Word word) {
        if (word == null) {
            return null;
        }
        return WordVO.builder()
                .id(word.getId())
                .spelling(word.getSpelling())
                .phoneticUk(word.getPhoneticUk())
                .phoneticUs(word.getPhoneticUs())
                .definition(word.getDefinition())
                .exampleEn(word.getExampleEn())
                .exampleCn(word.getExampleCn())
                .build();
    }

    public static List<WordVO> toVOList(List<Word> words) {
        return words == null ? List.of() : words.stream().map(WordConverter::toVO).toList();
    }
}
