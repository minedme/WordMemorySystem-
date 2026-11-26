package com.ljw.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解，标注在 Controller 的写操作方法上，由切面异步落 {@code sys_log}。
 *
 * <p>只标"改变了系统状态、事后需要追责"的接口——查询接口不标：
 * 每个请求都落一条日志，日志表很快就会比业务表还大，而审计价值为零。</p>
 *
 * <p>用法：</p>
 * <pre>{@code
 * @OperationLog(action = "BOOK_CREATE", target = "word_book", recordResult = true)
 * public ResponseEntity<...> create(...)
 * }</pre>
 *
 * <p>【强制】返回体里带令牌、密码的接口必须保持 {@code recordResult = false}（默认值），
 * 否则敏感数据会被原样写进日志表。入参一侧由切面统一脱敏，无需调用方处理。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {

    /**
     * 动作类型，落 {@code sys_log.action}。
     *
     * <p>列宽 50，用大写下划线常量风格（{@code LOGIN}、{@code BOOK_CREATE}），
     * 前端按它筛选，不要写成中文或自由文本。</p>
     */
    String action();

    /**
     * 操作目标，落 {@code sys_log.target}。
     *
     * <p>留空则由切面填 {@code 类名#方法名}——排查"这条日志是谁写的"时最直接。
     * 有明确资源类型时写成 {@code word_book} 这类短标识，具体 ID 由 {@code recordResult}
     * 带出来，避免同一动作产生无数种 target 值，让筛选失去意义。</p>
     */
    String target() default "";

    /**
     * 是否记录入参（默认记录）。
     *
     * <p>切面会按字段名脱敏（password / token / secret / authorization 一律替换为 {@code ***}），
     * 并把长文本截断到 300 字符；无法序列化的参数（文件流、请求对象）直接跳过。</p>
     */
    boolean recordArgs() default true;

    /**
     * 是否记录返回值（默认不记录）。
     *
     * <p>默认关闭有两个原因：① 列表、详情类返回体动辄几十 KB，截断后也没有审计价值；
     * ② 登录、刷新令牌的返回值里带 JWT，落库等于把凭据抄进了审计表。</p>
     */
    boolean recordResult() default false;
}
