package com.ljw.mapper;

import com.ljw.entity.QuizRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 测试流水数据访问，SQL 见 {@code resources/mapper/study/QuizRecordMapper.xml}。
 *
 * <p>测试结果<b>只记流水，不影响进度</b>：答错不该把已经掌握的词打回复习。</p>
 */
public interface QuizRecordMapper {

    /** 单条写入（测试题逐题判分后逐条插入，一次测试最多 50 条） */
    int insert(QuizRecord record);

    /** 批量写入，减少往返 */
    int batchInsert(@Param("records") List<QuizRecord> records);
}
