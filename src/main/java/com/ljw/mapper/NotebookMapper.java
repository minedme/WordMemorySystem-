package com.ljw.mapper;

import com.ljw.vo.NotebookItemVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * notebook 数据访问，SQL 见 {@code resources/mapper/notebook/NotebookMapper.xml}。
 *
 * <p>【强制】新增走 {@link #insertIgnore}（{@code INSERT IGNORE}），不做"先查后插"：
 * 并发双击时两者都会查到"不存在"，然后一个成功一个撞 {@code uk_user_word} 报 409，
 * 而收藏本来就该幂等成功。</p>
 */
public interface NotebookMapper {

    /**
     * 幂等插入。
     *
     * @return 1 表示新加入，0 表示已收藏（被唯一键忽略）
     */
    int insertIgnore(@Param("userId") Long userId,
                     @Param("wordId") Long wordId,
                     @Param("source") String source);

    /** 按用户 + 单词删除，返回 0 表示本来就没收藏（调用方按幂等处理） */
    int deleteByUserAndWord(@Param("userId") Long userId, @Param("wordId") Long wordId);

    /** 是否已收藏，用于区分"新加入"与"已存在"（两个都给 201，但日志要能分清） */
    int countByUserAndWord(@Param("userId") Long userId, @Param("wordId") Long wordId);

    /**
     * 分页联查单词与生词本元信息。
     *
     * <p>一条 SQL 取全，禁止"先查生词本再循环查 word"——那是典型 N+1。
     * 关键字模糊匹配带前导 {@code %} 用不上索引，但已被 {@code user_id} 裁到该用户的小集合
     * （{@code idx_user_time}），量级可控。</p>
     */
    List<NotebookItemVO> selectPage(@Param("userId") Long userId,
                                    @Param("keyword") String keyword,
                                    @Param("source") String source);
}
