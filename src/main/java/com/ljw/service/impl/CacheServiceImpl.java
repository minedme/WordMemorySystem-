package com.ljw.service.impl;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.service.CacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 缓存清理实现。
 *
 * <p>用 {@code SCAN} 而不是 {@code KEYS}：{@code KEYS *} 在百万级键的实例上会阻塞 Redis
 * 数秒，期间所有请求排队——这是运维事故的经典成因。SCAN 是游标式增量遍历，
 * 单次只回一小批。</p>
 *
 * <p>删除也是分批的（500/批）：一次 DEL 十万个键同样会阻塞。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheServiceImpl implements CacheService {

    /** 白名单：对外暴露的键名 → Redis 键前缀 */
    private static final Map<String, String> ALLOWED = Map.of(
            "wordbook", "cache:wordbook:",
            "word", "cache:word:",
            "stats", "stats:",
            "rank", "rank:");

    /** SCAN 每批建议返回的元素数 */
    private static final int SCAN_BATCH = 500;

    private final StringRedisTemplate redisTemplate;

    @Override
    public int evict(String cacheKey) {
        String key = cacheKey == null ? "" : cacheKey.trim().toLowerCase(Locale.ROOT);
        String prefix = ALLOWED.get(key);
        if (prefix == null) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "不支持的缓存键：" + cacheKey + "，可选值 " + ALLOWED.keySet());
        }

        int deleted = 0;
        ScanOptions options = ScanOptions.scanOptions().match(prefix + "*").count(SCAN_BATCH).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            List<String> batch = new ArrayList<>(SCAN_BATCH);
            while (cursor.hasNext()) {
                batch.add(cursor.next());
                if (batch.size() >= SCAN_BATCH) {
                    deleted += deleteBatch(batch);
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                deleted += deleteBatch(batch);
            }
        } catch (Exception ex) {
            log.warn("缓存清理失败: key={}, 已删除={}, cause={}", key, deleted, ex.getMessage());
            throw new BusinessException(ResultCode.SERVICE_UNAVAILABLE, "缓存清理失败，请稍后重试");
        }

        log.info("缓存已清理: key={}, 删除键数={}", key, deleted);
        return deleted;
    }

    private int deleteBatch(List<String> keys) {
        Long removed = redisTemplate.delete(keys);
        return removed == null ? 0 : removed.intValue();
    }
}
