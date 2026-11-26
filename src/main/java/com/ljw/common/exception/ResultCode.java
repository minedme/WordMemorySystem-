package com.ljw.common.exception;

/**
 * 错误码枚举。
 *
 * <p>编码规则：5 位整数，<b>前 3 位对齐 HTTP 状态码</b>，后 2 位为业务细分（文档 5.5）。</p>
 *
 * <p>【强制】新增错误码必须先在此登记，禁止在业务代码里写裸数字；
 * 响应体只暴露 {@code message}，不得包含堆栈、SQL、表名。</p>
 */
public enum ResultCode {

    /** 成功 */
    SUCCESS(0, 200, "success"),

    // ---------------- 4xx 客户端 ----------------
    /** 业务处理失败（兜底） */
    BUSINESS_ERROR(40000, 400, "业务处理失败"),
    /** 参数校验失败 */
    PARAM_INVALID(40001, 400, "参数校验失败"),
    /** 当前状态不允许该操作 */
    STATE_CONFLICT(40002, 400, "当前状态不允许该操作"),
    /** 未登录或令牌失效 */
    UNAUTHORIZED(40101, 401, "未登录或登录已失效"),
    /** 用户名或密码错误（不区分用户不存在，防账号枚举） */
    PASSWORD_WRONG(40102, 401, "用户名或密码错误"),
    /** 无权限访问 */
    FORBIDDEN(40301, 403, "无权限访问"),
    /** 资源不存在 */
    NOT_FOUND(40401, 404, "资源不存在"),
    /** 请求方法不支持（如对只读接口发了 POST） */
    METHOD_NOT_ALLOWED(40501, 405, "请求方法不支持"),
    /** 记录已存在 */
    CONFLICT(40901, 409, "记录已存在"),
    /** 不支持的文件类型 */
    UNSUPPORTED_MEDIA(41501, 415, "不支持的文件类型"),
    /** 请求过于频繁 */
    TOO_MANY_REQUESTS(42901, 429, "请求过于频繁，请稍后再试"),
    /** 登录失败次数过多，账号临时锁定 */
    ACCOUNT_LOCKED(42902, 429, "登录失败次数过多，账号已临时锁定"),

    // ---------------- 5xx 服务端 ----------------
    /** 系统内部错误 */
    SYSTEM_ERROR(50000, 500, "系统内部错误"),
    /** 依赖服务不可用 */
    SERVICE_UNAVAILABLE(50301, 503, "依赖服务暂不可用，请稍后再试");

    private final int code;
    private final int httpStatus;
    private final String message;

    ResultCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
