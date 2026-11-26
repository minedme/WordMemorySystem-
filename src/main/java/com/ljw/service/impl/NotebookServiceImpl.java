package com.ljw.service.impl;

import com.github.pagehelper.PageHelper;
import com.ljw.common.context.UserContext;
import com.ljw.common.enums.NotebookSource;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.common.result.PageResult;
import com.ljw.dto.AddNotebookCommand;
import com.ljw.dto.NotebookQuery;
import com.ljw.entity.Word;
import com.ljw.mapper.NotebookMapper;
import com.ljw.mapper.WordMapper;
import com.ljw.service.NotebookService;
import com.ljw.util.PageUtils;
import com.ljw.vo.NotebookItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 生词本实现。
 *
 * <p>幂等的实现方式不是"先查再插"，而是让数据库来保证：
 * 插入用 {@code INSERT IGNORE} 撞唯一键静默成功，删除本来就不存在的行影响行数为 0。
 * 这样并发双击也不会出现"一次成功一次 409"。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotebookServiceImpl implements NotebookService {

    private final NotebookMapper notebookMapper;
    private final WordMapper wordMapper;
    private final PageUtils pageUtils;

    @Override
    public PageResult<NotebookItemVO> list(NotebookQuery query) {
        Long userId = UserContext.requireUserId();
        int page = pageUtils.resolvePage(query.getPage());
        int size = pageUtils.resolveSize(query.getSize());

        // 非法来源值直接 400，而不是"过滤不到任何数据"这种静默结果
        String source = trimToNull(query.getSource());
        if (source != null) {
            source = NotebookSource.of(source).name();
        }

        PageHelper.startPage(page, size);
        List<NotebookItemVO> rows = notebookMapper.selectPage(userId, trimToNull(query.getKeyword()), source);
        rows.forEach(item -> item.setSourceDesc(describe(item.getSource())));
        return pageUtils.of(page, size, rows);
    }

    @Override
    public void add(AddNotebookCommand command) {
        Long userId = UserContext.requireUserId();
        Long wordId = command.getWordId();
        requireWordExists(wordId);

        int inserted = notebookMapper.insertIgnore(userId, wordId, NotebookSource.MANUAL.name());
        log.info("收藏单词: userId={}, wordId={}, 新加入={}", userId, wordId, inserted > 0);
    }

    @Override
    public void remove(Long wordId) {
        Long userId = UserContext.requireUserId();
        int deleted = notebookMapper.deleteByUserAndWord(userId, wordId);
        log.info("移出生词本: userId={}, wordId={}, 实际删除={}", userId, wordId, deleted);
    }

    @Override
    public void collectForgotten(Long userId, Long wordId) {
        int inserted = notebookMapper.insertIgnore(userId, wordId, NotebookSource.FORGOTTEN.name());
        if (inserted > 0) {
            log.info("答错自动收录: userId={}, wordId={}", userId, wordId);
        }
    }

    /**
     * 收藏前校验单词存在。
     *
     * <p>不靠数据库外键报错来兜：那样用户拿到的是 500，而这里应该明确告诉它"这个词不存在"。
     * 逻辑删除的词同样视为不存在。</p>
     */
    private void requireWordExists(Long wordId) {
        Word word = wordMapper.selectById(wordId);
        if (word == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "单词不存在");
        }
    }

    private String describe(String source) {
        if (source == null) {
            return null;
        }
        try {
            return NotebookSource.of(source).getDesc();
        } catch (BusinessException ex) {
            return source;
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
