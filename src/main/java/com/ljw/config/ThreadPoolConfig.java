package com.ljw.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 线程池装配。
 *
 * <p>两个池都使用<b>有界队列 + CallerRunsPolicy</b>：宁可让调用线程变慢形成背压，
 * 也不能用无界队列把内存撑爆。<b>禁止</b>使用 {@code Executors} 工厂方法。</p>
 *
 * <p>线程名前缀分别为 {@code import-worker-} 与 {@code log-worker-}，
 * 出问题时能直接从日志线程名定位是哪个池。</p>
 */
@Configuration
public class ThreadPoolConfig {

    /** 导入线程池：低频重任务，核心 2 / 最大 4（受数据库连接池 20 约束） */
    @Bean(name = "importExecutor", destroyMethod = "shutdown")
    public ThreadPoolExecutor importExecutor() {
        return new ThreadPoolExecutor(
                2, 4,
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100),
                namedThreadFactory("import-worker-"),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    /** 日志线程池：只做落库，核心 1 / 最大 2 */
    @Bean(name = "logExecutor", destroyMethod = "shutdown")
    public ThreadPoolExecutor logExecutor() {
        return new ThreadPoolExecutor(
                1, 2,
                60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1000),
                namedThreadFactory("log-worker-"),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    private static ThreadFactory namedThreadFactory(String prefix) {
        AtomicInteger seq = new AtomicInteger(1);
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + seq.getAndIncrement());
            thread.setDaemon(false);
            return thread;
        };
    }
}
