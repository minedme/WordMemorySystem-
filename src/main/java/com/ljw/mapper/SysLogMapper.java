package com.ljw.mapper;

import com.ljw.entity.SysLog;
import com.ljw.vo.OperationLogVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * sys_log 数据访问，SQL 见 {@code resources/mapper/log/SysLogMapper.xml}。
 *
 * <p>日志表<b>只增不改</b>：没有任何 update/delete 方法，也没有 {@code gmt_modified} 列。
 * 需要"修正"时新增一条，而不是改历史——否则审计意义就没了。</p>
 */
public interface SysLogMapper {

    /** 写入一条操作日志 */
    int insert(SysLog log);

    /**
     * 分页查询，按时间倒序。
     *
     * <p>所有条件都是可选的，{@code beginTime} 含、{@code endTime} 不含。
     * 左连接 {@code sys_user} 取昵称——一次 JOIN 取全，不做 N+1。</p>
     */
    List<OperationLogVO> selectPage(@Param("action") String action,
                                    @Param("userId") Long userId,
                                    @Param("beginTime") LocalDateTime beginTime,
                                    @Param("endTime") LocalDateTime endTime);
}
