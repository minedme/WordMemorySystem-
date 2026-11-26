package com.ljw.mapper;

import com.ljw.vo.CheckInCalendarVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * check_in 数据访问，SQL 见 {@code resources/mapper/checkin/CheckInMapper.xml}。
 *
 * <p>【强制】日统计的写入只能走 {@link #upsertTodayStats}：它把"从流水聚合"和
 * "按唯一键幂等写入"合成一条语句，不存在"查完再算完再写"的中间窗口，
 * 并发答题也不会把统计覆盖成旧值。</p>
 */
public interface CheckInMapper {

    /** 某天是否已打卡 */
    int countByUserAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    /**
     * 按当天学习流水重算并写入当日统计，重复执行结果一致。
     *
     * @return 1 新插入、2 更新、0 更新但值未变（MySQL affected rows 语义）
     */
    int upsertTodayStats(@Param("userId") Long userId, @Param("date") LocalDate date);

    /** 按月查打卡记录（{@code from} 含、{@code to} 不含） */
    List<CheckInCalendarVO> selectByMonth(@Param("userId") Long userId,
                                          @Param("from") LocalDate from,
                                          @Param("to") LocalDate to);

    /**
     * 最近若干条打卡日期，按日期倒序。
     *
     * <p>连续天数在 Service 里回溯计算，而不是用递归 CTE 或存储过程——
     * 单用户最多几千行，全取出来比让 SQL 方言绑死实现更可靠，跨月跨年天然正确。</p>
     */
    List<LocalDate> selectRecentDates(@Param("userId") Long userId, @Param("limit") int limit);

    /** 累计打卡天数 */
    int countByUser(@Param("userId") Long userId);

    /** 区间内打卡天数（{@code from} 含、{@code to} 不含） */
    int countByUserBetween(@Param("userId") Long userId,
                           @Param("from") LocalDate from,
                           @Param("to") LocalDate to);
}
