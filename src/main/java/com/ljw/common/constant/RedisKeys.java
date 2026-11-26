package com.ljw.common.constant;

/**
 * Redis Key 的唯一生成入口。
 *
 * <p>【强制】业务代码不得手拼 Key 字符串——改名时必然漏改，且无法静态检索。
 * Key 规范：{@code 业务域:对象:{标识}}，全小写、冒号分层、无空格无中文。</p>
 *
 * <p>完整清单与 TTL 见开发设计文档 8.2 节。</p>
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    /** 令牌黑名单：jti → "1"，TTL 与令牌剩余有效期一致 */
    public static String authBlacklist(String jti) {
        return "auth:blacklist:" + jti;
    }

    /** 用户令牌版本本地缓存失配时的兜底键（过滤器用，60 秒过期） */
    public static String authTokenVersion(Long userId) {
        return "auth:ver:" + userId;
    }

    /** 登录失败计数，10 分钟窗口 */
    public static String loginFail(String username) {
        return "login:fail:" + username;
    }

    /** 词书缓存 */
    public static String cacheWordBook(Long bookId) {
        return "cache:wordbook:" + bookId;
    }

    /** 单词缓存 */
    public static String cacheWord(Long wordId) {
        return "cache:word:" + wordId;
    }

    /** 待复习队列：member = wordId，score = 下次复习时间毫秒戳 */
    public static String reviewDue(Long userId) {
        return "review:due:" + userId;
    }

    /** 学习会话 Hash */
    public static String studySession(String sessionId) {
        return "study:session:" + sessionId;
    }

    /** 测试会话 Hash（题干 + 服务端判分用的答案） */
    public static String quizSession(String sessionId) {
        return "quiz:session:" + sessionId;
    }

    /** 打卡位图，按月一个 Key，bit = 日 - 1 */
    public static String checkInBitmap(Long userId, String yyyyMM) {
        return "checkin:" + userId + ":" + yyyyMM;
    }

    /** 周榜（ISO 周，如 2026-W48） */
    public static String rankWeek(String isoWeek) {
        return "rank:week:" + isoWeek;
    }

    /** 月榜（yyyy-MM） */
    public static String rankMonth(String yearMonth) {
        return "rank:month:" + yearMonth;
    }

    /** 总榜 */
    public static String rankAll() {
        return "rank:all";
    }

    /** 导入任务进度 */
    public static String importProgress(String taskId) {
        return "import:progress:" + taskId;
    }

    /**
     * 导入幂等键：文件 MD5 + 操作人 + 目标词书。
     *
     * <p>【强制】必须带 {@code bookId}：同一份词表导进两个词书是两个独立任务，
     * 少这一维会导致第二次提交直接命中第一次的进度、<b>什么都不做却返回成功</b>。
     * 未指定词书时用 {@code 0} 占位。</p>
     */
    public static String importIdempotent(String fileMd5, Long operatorId, Long bookId) {
        return "import:task:" + fileMd5 + ":" + operatorId + ":" + (bookId == null ? 0 : bookId);
    }

    /** 学习总览统计缓存 */
    public static String statsOverview(Long userId) {
        return "stats:overview:" + userId;
    }

    /** 系统统计缓存（后台） */
    public static String statsSystem() {
        return "stats:system";
    }
}
