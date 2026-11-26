package com.ljw.common.result;

import com.ljw.common.exception.ResultCode;

/**
 * 统一响应体。
 *
 * <p>结构：{@code code}（0 成功）、{@code message}（可直接展示给用户）、
 * {@code data}（业务数据，无数据为 null）、{@code timestamp}（服务端毫秒戳）。</p>
 *
 * <p>【强制】只允许通过静态工厂构造，禁止在 Controller 里手工拼 Map；
 * 204 接口不返回本结构（无 body）。</p>
 *
 * @param <T> 业务数据类型
 */
public class Result<T> {

    private final int code;
    private final String message;
    private final T data;
    private final long timestamp;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    /** 成功，无数据 */
    public static Result<Void> ok() {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), null);
    }

    /** 成功，带数据 */
    public static <T> Result<T> ok(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /** 失败，使用错误码默认文案 */
    public static <T> Result<T> fail(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /** 失败，自定义面向用户的提示 */
    public static <T> Result<T> fail(ResultCode resultCode, String message) {
        return new Result<>(resultCode.getCode(), message, null);
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
