package com.ljw.service;

/**
 * 缓存清理服务（仅 ADMIN）。
 *
 * <p>只允许清理<b>白名单</b>里的四类键：{@code wordbook} / {@code word} / {@code stats} / {@code rank}。
 * 这个限制不是形式主义：{@code auth:*}（令牌黑名单）、{@code study:session:*}（进行中的会话）、
 * {@code import:progress:*}（导入任务进度）如果被清掉，一次误操作就能让所有人掉线、
 * 让用户正在做的题凭空消失、让导入任务永远停在 50%。</p>
 */
public interface CacheService {

    /**
     * 按白名单键清理对应前缀的缓存。
     *
     * @param cacheKey wordbook / word / stats / rank（大小写不敏感）
     * @return 实际删除的键数量，用于写操作日志
     */
    int evict(String cacheKey);
}
