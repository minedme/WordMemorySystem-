package com.ljw.service;

import com.ljw.common.result.PageResult;
import com.ljw.dto.OperationLogQuery;
import com.ljw.vo.OperationLogVO;

/**
 * 操作日志服务：异步落库 + 条件分页查询。
 *
 * <p>落库是<b>异步</b>的（{@code logExecutor}）：写日志不该拖慢业务请求，
 * 也不该因为日志表挂了让用户操作失败。代价是"刚发生的操作可能晚几十毫秒才出现在列表里"，
 * 对审计场景完全可接受。</p>
 */
public interface OperationLogService {

    /**
     * 记录一条操作日志（异步，永不抛异常）。
     *
     * @param userId 操作人，匿名传 null
     * @param action 动作类型，如 LOGIN / CACHE_EVICT
     * @param target 操作目标
     * @param ip     来源 IP
     * @param detail 结果摘要，超长会截断到 1000 字符
     */
    void record(Long userId, String action, String target, String ip, String detail);

    /** 分页查询，按时间倒序 */
    PageResult<OperationLogVO> list(OperationLogQuery query);
}
