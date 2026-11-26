package com.ljw.common.exception;

/**
 * 业务可预期异常。
 *
 * <p>由 {@link GlobalExceptionHandler} 统一转成 HTTP 状态码 + 统一响应体；
 * 日志按 warn 级别记录，<b>不打印堆栈</b>（堆栈只对未知异常有意义）。</p>
 *
 * <p>【禁止】用它表达系统错误（数据库连不上、空指针），那些交给 50000 兜底。</p>
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码枚举，非空 */
    private final ResultCode resultCode;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }

    /**
     * @param resultCode 错误码，决定 code 与 HTTP 状态
     * @param message    面向用户的具体提示，会覆盖枚举里的默认文案
     */
    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }

    public ResultCode getResultCode() {
        return resultCode;
    }

    public int getCode() {
        return resultCode.getCode();
    }

    public int getHttpStatus() {
        return resultCode.getHttpStatus();
    }
}
