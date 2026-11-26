package com.ljw.security;

import com.ljw.entity.User;
import com.ljw.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户令牌版本缓存。
 *
 * <p>过滤器每个请求都要比对 {@code sys_user.token_version}，直接查库会把
 * 用户表打成热点。这里用 60 秒本地缓存挡住绝大部分查询；禁用用户、改密、
 * 重置密码后必须调用 {@link #evict(Long)} 主动失效，否则最长 60 秒内旧令牌仍可用。</p>
 *
 * <p>单实例部署够用。将来上多实例，改成 Redis 缓存或直接用 Redis 发布订阅广播失效事件。</p>
 */
@Component
@RequiredArgsConstructor
public class TokenVersionCache {

    private static final long TTL_MILLIS = 60_000L;

    private final UserMapper userMapper;

    private final Map<Long, CachedVersion> cache = new ConcurrentHashMap<>();

    /** 令牌版本是否与库中一致；用户不存在（已删除）一律不匹配 */
    public boolean matches(Long userId, Integer tokenVersion) {
        Integer current = get(userId);
        return current != null && current.equals(tokenVersion);
    }

    public Integer get(Long userId) {
        long now = System.currentTimeMillis();
        CachedVersion cached = cache.get(userId);
        if (cached != null && cached.expireAt > now) {
            return cached.version;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            cache.remove(userId);
            return null;
        }
        Integer version = user.getTokenVersion();
        cache.put(userId, new CachedVersion(version, now + TTL_MILLIS));
        return version;
    }

    public void evict(Long userId) {
        cache.remove(userId);
    }

    private record CachedVersion(Integer version, long expireAt) {
    }
}
