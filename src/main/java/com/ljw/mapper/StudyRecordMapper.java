package com.ljw.mapper;

import com.ljw.entity.StudyRecord;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

/**
 * 学习流水数据访问，SQL 见 {@code resources/mapper/study/StudyRecordMapper.xml}。
 *
 * <p>流水表只增不改：它是统计、排行、打卡的唯一事实来源，任何"修正"都应新增一条，
 * 而不是 UPDATE 历史行。</p>
 */
public interface StudyRecordMapper {

    /** 写入一条答题流水 */
    int insert(StudyRecord record);

    /**
     * 统计某用户某天某类动作的答题次数，用于每日额度截断。
     *
     * <p>按 {@code gmt_create} 的日期过滤，走 {@code idx_user_time}；
     * 不要用 {@code DATE(gmt_create)}，那会让索引失效。</p>
     */
    int countByUserAndActionOnDate(@Param("userId") Long userId,
                                   @Param("action") String action,
                                   @Param("date") LocalDate date);
}
