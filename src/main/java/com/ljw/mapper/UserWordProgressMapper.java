package com.ljw.mapper;

import com.ljw.entity.UserWordProgress;
import com.ljw.vo.ReviewDueBucketVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户单词进度数据访问，SQL 见 {@code resources/mapper/study/UserWordProgressMapper.xml}。
 *
 * <p>【强制】写进度只能走 {@link #upsert}（{@code ON DUPLICATE KEY UPDATE}），
 * 不允许"先查后插"——并发提交同一单词时会撞 {@code uk_user_word}。</p>
 */
public interface UserWordProgressMapper {

    /** 查单个单词的进度，首次学习返回 null */
    UserWordProgress selectByUserAndWord(@Param("userId") Long userId, @Param("wordId") Long wordId);

    /** 批量查进度，会话卡片展示状态时用（一次 IN 查完） */
    List<UserWordProgress> selectByUserAndWordIds(@Param("userId") Long userId,
                                                  @Param("wordIds") List<Long> wordIds);

    /** 原子 UPSERT：命中 {@code (user_id, word_id)} 唯一键时覆盖复习参数 */
    int upsert(UserWordProgress progress);

    /** 取已到期的复习词 ID（MySQL 兜底路径，Redis 队列失效时用），按到期时间升序 */
    List<Long> selectDueWordIds(@Param("userId") Long userId,
                                @Param("deadline") LocalDateTime deadline,
                                @Param("limit") int limit);

    /** 重建复习队列用：取未来一段时间内到期的词，分批写入 ZSet */
    List<UserWordProgress> selectDueWithin(@Param("userId") Long userId,
                                           @Param("deadline") LocalDateTime deadline,
                                           @Param("limit") int limit);

    /**
     * 测试出题候选：该用户在该词书内已学（{@code status != NEW}）的词。
     *
     * <p>{@code ORDER BY RAND()} 只作用在这个人的已学子集上（通常几十到几千行），
     * 调用方把 {@code limit} 压到 50 以内，不会出现"全表随机排序"。</p>
     */
    List<Long> selectQuizCandidateWordIds(@Param("userId") Long userId,
                                          @Param("bookId") Long bookId,
                                          @Param("limit") int limit);

    /** 某词书内该用户已学的单词数（后台统计与计划进度用） */
    int countLearnedInBook(@Param("userId") Long userId, @Param("bookId") Long bookId);

    /**
     * 统计此刻已到期的词数（{@code next_review_at <= deadline}）。
     *
     * <p>Redis 的 {@code ZCOUNT} 是首选路径，这里是队列不可用时的兜底；
     * 队列只装"未来 30 天内到期"的成员，超出窗口的数据只有它能数准。</p>
     */
    int countDue(@Param("userId") Long userId, @Param("deadline") LocalDateTime deadline);

    /**
     * 按天统计到期词数，用于"未来 N 天待复习分布"。
     *
     * <p>{@code from}/{@code to} 由调用方限定在 7 天内，先用 {@code idx_user_next}
     * 把范围裁小，再对裁出来的几十行做 {@code DATE_FORMAT} 分组——分组函数不参与索引查找，
     * 所以不会退化成全表扫描。</p>
     */
    List<ReviewDueBucketVO> countDueByDay(@Param("userId") Long userId,
                                          @Param("from") LocalDateTime from,
                                          @Param("to") LocalDateTime to);
}
