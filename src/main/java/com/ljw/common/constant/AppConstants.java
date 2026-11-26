package com.ljw.common.constant;

import java.math.BigDecimal;

/**
 * 全局常量。
 *
 * <p>【强制】业务代码禁止出现魔法值：分页边界、SM-2 参数、批量大小、限额阈值一律引用本类。
 * 凡是"枚举能表达的状态"不放在这里，放 {@code com.ljw.common.enums}。</p>
 */
public final class AppConstants {

    private AppConstants() {
    }

    // ---------------- 分页 ----------------
    /** 默认每页条数 */
    public static final int DEFAULT_PAGE_SIZE = 10;
    /** 每页最大条数，超过直接 400，不做静默截断 */
    public static final int MAX_PAGE_SIZE = 100;
    /** 单次 IN 查询的最大元素个数，超过必须拆批 */
    public static final int IN_QUERY_MAX_SIZE = 1000;

    // ---------------- SM-2 算法 ----------------
    /** 质量分下界 */
    public static final int QUALITY_MIN = 0;
    /** 质量分上界 */
    public static final int QUALITY_MAX = 5;
    /** 通过阈值：quality 小于该值视为遗忘 */
    public static final int QUALITY_PASS = 3;
    /** 新词的初始难度因子 */
    public static final BigDecimal INITIAL_EASE_FACTOR = new BigDecimal("2.50");
    /** 难度因子下限，再低会导致间隔增长停滞 */
    public static final BigDecimal MIN_EASE_FACTOR = new BigDecimal("1.30");
    /** 首次通过后的间隔（天） */
    public static final int FIRST_INTERVAL_DAYS = 1;
    /** 第二次通过后的间隔（天） */
    public static final int SECOND_INTERVAL_DAYS = 6;
    /** 掌握判定：最小间隔天数 */
    public static final int MASTER_MIN_INTERVAL_DAYS = 21;
    /** 掌握判定：最小连续答对次数 */
    public static final int MASTER_MIN_REPETITIONS = 5;
    /** 间隔上限（36500 天 = 100 年），溢出保护 */
    public static final int MAX_INTERVAL_DAYS = 36500;

    // ---------------- 学习会话 ----------------
    /** 会话默认存活小时数（可通过 app.study.session-ttl-hours 覆盖） */
    public static final int DEFAULT_SESSION_TTL_HOURS = 2;
    /**
     * "不属于任何词书"的占位 ID。
     *
     * <p>{@code user_word_progress.book_id} 是 {@code NOT NULL}，但计划结束后复习的会话
     * 没有词书可用；填 0 而不是 null，避免"无计划复习"直接把写入打回 500。
     * 0 与所有自增主键都不冲突，也不会命中任何关联查询。</p>
     */
    public static final long NO_BOOK_ID = 0L;

    // ---------------- 统计与排行 ----------------
    /** 趋势查询最大天数 */
    public static final int TREND_MAX_DAYS = 90;
    /** 排行榜默认返回条数 */
    public static final int LEADERBOARD_DEFAULT_LIMIT = 50;
    /** 排行榜最大返回条数 */
    public static final int LEADERBOARD_MAX_LIMIT = 100;

    // ---------------- 导入 ----------------
    /** 导入批处理大小 */
    public static final int IMPORT_BATCH_SIZE = 500;
    /** 导入文件大小上限（MB） */
    public static final int MAX_IMPORT_FILE_MB = 20;
    /** 导入失败行摘要最多保留条数 */
    public static final int IMPORT_FAIL_DETAIL_LIMIT = 3;

    // ---------------- 认证 ----------------
    /** 登录失败锁定阈值（次） */
    public static final int LOGIN_FAIL_THRESHOLD = 5;
    /** 登录失败锁定窗口（分钟） */
    public static final int LOGIN_LOCK_MINUTES = 10;

    // ---------------- 日志 ----------------
    /** 操作日志 detail 字段最大长度 */
    public static final int LOG_DETAIL_MAX_LENGTH = 1000;
}
