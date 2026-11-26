package com.ljw.service.impl;

import com.github.pagehelper.PageHelper;
import com.ljw.common.constant.AppConstants;
import com.ljw.common.context.UserContext;
import com.ljw.common.result.PageResult;
import com.ljw.dto.OperationLogQuery;
import com.ljw.entity.SysLog;
import com.ljw.mapper.SysLogMapper;
import com.ljw.service.OperationLogService;
import com.ljw.util.PageUtils;
import com.ljw.vo.OperationLogVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 操作日志实现。
 *
 * <p>落库在线程池里做，异常在 worker 线程内被吞掉——如果让它抛出去，
 * 只会变成一条"未捕获异常"日志，业务方仍然收不到任何反馈，反而更吵。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final SysLogMapper sysLogMapper;
    private final PageUtils pageUtils;

    @Qualifier("logExecutor")
    private final ThreadPoolExecutor logExecutor;

    @Override
    public void record(Long userId, String action, String target, String ip, String detail) {
        SysLog entity = new SysLog();
        entity.setUserId(userId);
        entity.setAction(action);
        entity.setTarget(truncate(target, 200));
        entity.setIp(truncate(ip, 64));
        entity.setDetail(truncate(detail, AppConstants.LOG_DETAIL_MAX_LENGTH));

        try {
            logExecutor.execute(() -> {
                try {
                    sysLogMapper.insert(entity);
                } catch (Exception ex) {
                    log.warn("操作日志落库失败，已忽略: action={}, cause={}", action, ex.getMessage());
                }
            });
        } catch (Exception ex) {
            // 队列满 + 拒绝策略异常：宁可丢日志，不能让业务失败
            log.warn("操作日志提交线程池失败，已丢弃: action={}, cause={}", action, ex.getMessage());
        }
    }

    @Override
    public PageResult<OperationLogVO> list(OperationLogQuery query) {
        Long userId = UserContext.requireUserId();
        int page = pageUtils.resolvePage(query.getPage());
        int size = pageUtils.resolveSize(query.getSize());

        PageHelper.startPage(page, size);
        // 只有查自己时才带 userId 过滤；查别人是管理员行为，由 @PreAuthorize 拦住
        List<OperationLogVO> rows = sysLogMapper.selectPage(
                trimToNull(query.getAction()), query.getUserId(), query.getBeginTime(), query.getEndTime());
        log.debug("查询操作日志: operator={}, 条数={}", userId, rows.size());
        return pageUtils.of(page, size, rows);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
