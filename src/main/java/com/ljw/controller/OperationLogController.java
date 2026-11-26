package com.ljw.controller;

import com.ljw.common.result.PageResult;
import com.ljw.common.result.Result;
import com.ljw.dto.OperationLogQuery;
import com.ljw.service.OperationLogService;
import com.ljw.vo.OperationLogVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志查询（#42，仅 ADMIN）。
 *
 * <p>日志本身是审计依据，所以这里<b>没有</b>删除或修改接口——包括管理员在内，
 * 任何人都不该能改历史记录。</p>
 */
@RestController
@RequestMapping("/api/operation-logs")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogService operationLogService;

    /** 分页查询：动作精确匹配、操作人、时间范围（左闭右开），按时间倒序 */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<OperationLogVO>> list(OperationLogQuery query) {
        return Result.ok(operationLogService.list(query));
    }
}
