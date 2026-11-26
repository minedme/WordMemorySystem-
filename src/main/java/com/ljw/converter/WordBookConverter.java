package com.ljw.converter;

import com.ljw.entity.WordBook;
import com.ljw.vo.WordBookVO;

/**
 * 词书 DO → VO 转换。
 *
 * <p>【强制】字段裁剪只在这里做：{@code isDeleted}、{@code gmtModified}
 * 不对外暴露。{@code createdByName} 需要额外查询，由 Service 在详情场景回填，
 * 转换器本身保持无依赖、可静态调用。</p>
 */
public final class WordBookConverter {

    private WordBookConverter() {
    }

    public static WordBookVO toVO(WordBook book) {
        if (book == null) {
            return null;
        }
        return WordBookVO.builder()
                .id(book.getId())
                .name(book.getName())
                .category(book.getCategory())
                .description(book.getDescription())
                .cover(book.getCover())
                .wordCount(book.getWordCount())
                .isPublic(book.getIsPublic())
                .createdBy(book.getCreatedBy())
                .gmtCreate(book.getGmtCreate())
                .build();
    }
}
