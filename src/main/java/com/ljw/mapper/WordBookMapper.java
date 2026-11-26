package com.ljw.mapper;

import com.ljw.entity.WordBook;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 词书表数据访问，SQL 见 {@code resources/mapper/book/WordBookMapper.xml}。
 *
 * <p>【强制】所有查询必须带 {@code is_deleted = 0}；{@code word_count} 只能通过
 * {@link #updateWordCount} 维护，禁止业务代码直接 UPDATE 整行把它覆盖成旧值。</p>
 */
public interface WordBookMapper {

    /** 按主键查（仅未删除） */
    WordBook selectById(@Param("id") Long id);

    /**
     * 按主键查并加行锁（{@code SELECT ... FOR UPDATE}）。
     *
     * <p>所有会改动 {@code word_book_item} 的事务<b>必须先调用本方法</b>：
     * ① 锁住词书行把并发写串行化，避免两个请求都读到"还没关联"；
     * ② 更重要的是——加锁读会等前一个事务提交，本事务之后的普通读
     * 才建立快照，才能看到对方已提交的关联，否则 {@code COUNT} 会算出旧值
     * 并把正确值覆盖掉（RR 隔离级别下的丢失更新）。</p>
     */
    WordBook lockById(@Param("id") Long id);

    /** 按名称查（仅未删除），新建与改名时查重 */
    WordBook selectByName(@Param("name") String name);

    /**
     * 分页条件查询，由 PageHelper 在调用前 startPage。
     *
     * @param category   分类，null/空 表示不限
     * @param keyword    名称或简介模糊匹配，null/空 表示不限
     * @param publicOnly true 时只返回公开词书（非管理员视角）
     */
    List<WordBook> selectList(@Param("category") String category,
                              @Param("keyword") String keyword,
                              @Param("publicOnly") boolean publicOnly);

    /** 新增，回填自增主键 */
    int insert(WordBook wordBook);

    /** 全量更新可编辑字段（名称、分类、简介、封面、是否公开） */
    int update(WordBook wordBook);

    /** 逻辑删除 */
    int deleteById(@Param("id") Long id);

    /**
     * 按 {@code word_book_item} 的实际行数重算并回写冗余单词数。
     *
     * <p>用一条 {@code UPDATE ... SET word_count = (SELECT COUNT(*) ...)} 完成，
     * 而不是"先查后写"：UPDATE 的子查询是<b>当前读</b>，能看到最新已提交数据，
     * 不受事务快照影响（导入线程没有事务，正是靠这一点保证准确）。</p>
     */
    int updateWordCount(@Param("id") Long id);

    /** 未删除词书总数，后台统计用 */
    long countAll();
}
