package com.ljw.service;

import com.ljw.common.result.PageResult;
import com.ljw.dto.AddWordsCommand;
import com.ljw.dto.WordBookCreateCommand;
import com.ljw.dto.WordBookQuery;
import com.ljw.dto.WordBookUpdateCommand;
import com.ljw.vo.AddWordsResultVO;
import com.ljw.vo.WordBookVO;
import com.ljw.vo.WordVO;

import java.util.List;

/**
 * 词书服务：词书 CRUD、词书内单词分页、关联维护。
 *
 * <p>所有涉及 {@code word_book_item} 的写操作都必须在<b>同一事务</b>内完成
 * "改关联 → 重算 word_count → 清缓存"三步，否则详情页数字会漂移。</p>
 */
public interface WordBookService {

    /** 分页查询词书：非管理员只能看到公开词书 */
    PageResult<WordBookVO> list(WordBookQuery query);

    /** 词书详情；不存在或无权查看一律 404，不泄露"存在但私有" */
    WordBookVO detail(Long id);

    /** 词书内单词分页，按 sort_no 升序 */
    PageResult<WordVO> words(Long bookId, Integer page, Integer size);

    /** 新建词书，返回主键 */
    Long create(WordBookCreateCommand command);

    /** 修改词书 */
    WordBookVO update(Long id, WordBookUpdateCommand command);

    /** 逻辑删除词书，同时清空关联 */
    void delete(Long id);

    /** 批量关联单词，自动过滤已关联与不存在的 ID */
    AddWordsResultVO addWords(Long bookId, AddWordsCommand command);

    /**
     * 把一批单词并入词书（导入完成后调用）。
     *
     * <p>与 {@link #addWords} 的差别只在入参形态：这里拿到的 ID 已经过拼写匹配，
     * 不再校验存在性，但同样<b>先锁词书行</b>——否则两个并发导入会各自从
     * {@code MAX(sort_no)} 起排，序号撞车导致分页次序不稳定。</p>
     *
     * @return 实际新增的关联数
     */
    int linkWords(Long bookId, List<Long> wordIds);

    /** 移除单个关联；关联不存在时幂等成功 */
    void removeWord(Long bookId, Long wordId);

    /** 重算并回写冗余单词数（导入完成后由导入服务调用） */
    void refreshWordCount(Long bookId);
}
