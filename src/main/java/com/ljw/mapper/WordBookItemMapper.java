package com.ljw.mapper;

import com.ljw.entity.WordBookItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 词书-单词关联数据访问，SQL 见 {@code resources/mapper/book/WordBookItemMapper.xml}。
 *
 * <p>【强制】关联变更后必须调用 {@link #countByBook} 重算并回写
 * {@code word_book.word_count}，且在同一事务内完成；{@code uk_book_word}
 * 唯一索引是并发重复插入的最终兜底。</p>
 */
public interface WordBookItemMapper {

    /** 词书内已关联的单词 ID，批量加词时用于过滤 */
    List<Long> selectWordIdsByBook(@Param("bookId") Long bookId);

    /** 当前最大排序号，空词书返回 0 */
    int selectMaxSortNo(@Param("bookId") Long bookId);

    /** 批量插入关联，单批 ≤ 500，重复键按无操作处理 */
    int batchInsert(@Param("items") List<WordBookItem> items);

    /** 移除单个关联，返回影响行数（0 表示本来就不存在） */
    int deleteByBookAndWord(@Param("bookId") Long bookId, @Param("wordId") Long wordId);

    /** 清空词书全部关联，删除词书时调用 */
    int deleteByBookId(@Param("bookId") Long bookId);

    /** 统计词书内关联总数，用于回写冗余字段 */
    int countByBook(@Param("bookId") Long bookId);

    /**
     * 取该词书内该用户<b>还没学过</b>的单词 ID，按 {@code sort_no} 升序。
     *
     * <p>学习会话取新词专用：{@code LEFT JOIN user_word_progress ... IS NULL}
     * 就是"没有进度行"的意思，走 {@code idx_book_sort} 顺序扫描，取够即停。</p>
     */
    List<Long> selectUnlearnedWordIds(@Param("bookId") Long bookId,
                                      @Param("userId") Long userId,
                                      @Param("limit") int limit);

    /**
     * 从词书里<b>随机</b>取单词 ID（含已学过的），随机学习模式专用。
     *
     * <p>用 {@code ORDER BY RAND()} 而不是随机偏移：词书规模在万级以内，
     * 排序代价可以接受，且不会因为 {@code sort_no} 有空洞而抽不到尾部词。
     * 若将来词书涨到十万级，再换成"按 id 随机偏移 + 二分补齐"的方案。</p>
     */
    List<Long> selectRandomWordIds(@Param("bookId") Long bookId, @Param("limit") int limit);
}
