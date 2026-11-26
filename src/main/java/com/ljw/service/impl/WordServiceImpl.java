package com.ljw.service.impl;

import com.github.pagehelper.PageHelper;
import com.ljw.common.constant.AppConstants;
import com.ljw.common.result.PageResult;
import com.ljw.converter.WordConverter;
import com.ljw.dto.WordQuery;
import com.ljw.entity.Word;
import com.ljw.mapper.WordMapper;
import com.ljw.service.WordService;
import com.ljw.util.PageUtils;
import com.ljw.vo.WordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 单词实现。
 *
 * <p>检索只做两种匹配：拼写前缀（走 {@code uk_spelling} 索引）与释义包含（TEXT 全表过滤），
 * 因此该接口不对外开放，仅管理员可用。</p>
 */
@Service
@RequiredArgsConstructor
public class WordServiceImpl implements WordService {

    private final WordMapper wordMapper;
    private final PageUtils pageUtils;

    @Override
    public PageResult<WordVO> search(WordQuery query) {
        int page = pageUtils.resolvePage(query.getPage());
        int size = pageUtils.resolveSize(query.getSize());

        PageHelper.startPage(page, size);
        List<Word> rows = wordMapper.selectPage(trimToNull(query.getKeyword()));
        return pageUtils.of(page, size, rows, WordConverter::toVO);
    }

    @Override
    public List<WordVO> listByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        // 去重 + 分批：IN 的元素个数必须有上界，否则大词书复习会拼出超长 SQL
        List<Long> distinct = new ArrayList<>(new LinkedHashSet<>(ids));
        List<Word> words = new ArrayList<>(distinct.size());
        for (int from = 0; from < distinct.size(); from += AppConstants.IN_QUERY_MAX_SIZE) {
            int to = Math.min(from + AppConstants.IN_QUERY_MAX_SIZE, distinct.size());
            words.addAll(wordMapper.selectByIds(distinct.subList(from, to)));
        }
        return WordConverter.toVOList(words);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
