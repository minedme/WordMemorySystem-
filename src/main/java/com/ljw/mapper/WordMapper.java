package com.ljw.mapper;

import com.ljw.entity.Word;
import com.ljw.vo.WordVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 单词表数据访问，SQL 见 {@code resources/mapper/book/WordMapper.xml}。
 *
 * <p>【强制】按 ID 批量取词一律走 {@link #selectByIds}（单条 IN），
 * 禁止在循环里逐个 selectById——1 万词就是 1 万次往返。</p>
 *
 * <p>{@link #selectPageByBook} 是联表投影，直接映射到 {@link WordVO}：
 * 只有它需要 {@code sort_no}，为一个字段单建 DO 反而增加一层无意义转换。</p>
 */
public interface WordMapper {

    /** 按主键查（仅未删除） */
    Word selectById(@Param("id") Long id);

    /** 按 ID 批量查（仅未删除）；调用方保证 ids 非空且 ≤ 500 */
    List<Word> selectByIds(@Param("ids") List<Long> ids);

    /** 按拼写批量查，导入时用于区分"新增"与"更新" */
    List<Word> selectBySpellings(@Param("spellings") List<String> spellings);

    /** 全局检索：拼写前缀或释义关键字分页，keyword 为空则全量分页 */
    List<Word> selectPage(@Param("keyword") String keyword);

    /** 词书内单词分页，按 sort_no 升序 */
    List<WordVO> selectPageByBook(@Param("bookId") Long bookId);

    /** 批量 UPSERT（以 spelling 唯一键去重），单批 ≤ 500 */
    int batchUpsert(@Param("words") List<Word> words);

    /** 单条新增，回填主键 */
    int insert(Word word);

    /** 未删除单词总数，后台统计用 */
    long countAll();
}
