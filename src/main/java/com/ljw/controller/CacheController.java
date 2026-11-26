package com.ljw.controller;

import com.ljw.common.context.UserContext;
import com.ljw.service.CacheService;
import com.ljw.service.OperationLogService;
import com.ljw.util.RequestUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 缓存清理（#44，仅 ADMIN）。
 *
 * <p>返回 204 而不是带"删了多少个键"的 200：客户端不需要这个数字，
 * 真正需要追溯的时候去看操作日志——所以这里把删除数量写进 {@code sys_log}。</p>
 */
@RestController
@RequestMapping("/api/caches")
@RequiredArgsConstructor
public class CacheController {

    private final CacheService cacheService;
    private final OperationLogService operationLogService;

    /** 按白名单键清理：wordbook / word / stats / rank，其他值返回 400 */
    @DeleteMapping("/{cacheKey}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> evict(@PathVariable String cacheKey, HttpServletRequest request) {
        int deleted = cacheService.evict(cacheKey);
        operationLogService.record(UserContext.requireUserId(), "CACHE_EVICT", cacheKey,
                RequestUtils.clientIp(request), "清理键数=" + deleted);
        return ResponseEntity.noContent().build();
    }
}
