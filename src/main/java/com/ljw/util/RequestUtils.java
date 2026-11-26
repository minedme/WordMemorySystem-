package com.ljw.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 请求信息提取。
 *
 * <p>取客户端 IP 时优先看 {@code X-Forwarded-For} 与 {@code X-Real-IP}：
 * 生产环境前面挂 Nginx 后，{@code getRemoteAddr()} 返回的是代理地址，
 * 日志里全是 {@code 127.0.0.1}，排障时毫无用处。</p>
 *
 * <p>注意：这两个头可以被客户端伪造，所以它只用于<b>记录</b>，不能用于鉴权或限流决策。</p>
 */
public final class RequestUtils {

    private static final String UNKNOWN = "unknown";

    private RequestUtils() {
    }

    /** 客户端 IP，无法判定时返回空串（不返回 null，日志表列是 NOT NULL） */
    public static String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        String ip = firstNonBlank(
                request.getHeader("X-Forwarded-For"),
                request.getHeader("X-Real-IP"),
                request.getRemoteAddr());
        // X-Forwarded-For 可能是 "client, proxy1, proxy2"，取第一个
        int comma = ip.indexOf(',');
        if (comma > 0) {
            ip = ip.substring(0, comma);
        }
        ip = ip.trim();
        if (ip.isEmpty()) {
            return "";
        }
        // 列宽 64，IPv6 最长 45，截断只是兜底
        return ip.length() > 64 ? ip.substring(0, 64) : ip;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank() && !UNKNOWN.equalsIgnoreCase(value)) {
                return value;
            }
        }
        return "";
    }
}
