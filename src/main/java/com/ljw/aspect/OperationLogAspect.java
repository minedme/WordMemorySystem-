package com.ljw.aspect;

import com.ljw.common.annotation.OperationLog;
import com.ljw.common.context.UserContext;
import com.ljw.common.result.Result;
import com.ljw.service.OperationLogService;
import com.ljw.util.JsonUtils;
import com.ljw.util.RequestUtils;
import com.ljw.vo.LoginVO;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 操作日志切面：拦截标注 {@code @OperationLog} 的 Controller 方法，
 * 异步记录操作人、动作、目标、IP、结果、耗时到 {@code sys_log}。
 *
 * <p>三条硬约束：</p>
 * <ol>
 *   <li><b>不影响业务</b>：落库走 {@code logExecutor} 异步线程，切面内任何异常（含序列化失败）
 *       都只 warn 不抛——日志写不进去是运维问题，不该让用户的操作失败；</li>
 *   <li><b>不改变返回</b>：{@code @Around} 必须原样返回 {@code proceed()} 的结果，
 *       业务异常也必须原样抛出，否则前端拿到的错误码会被"日志"改掉；</li>
 *   <li><b>不泄露凭据</b>：入参按字段名脱敏，返回体默认不落库（登录响应里有 JWT）。</li>
 * </ol>
 *
 * <p>操作人取值顺序：JWT 上下文 → 登录响应里的用户 ID。后者是必需的：
 * 登录接口执行时令牌还没签发，{@code UserContext} 是空的，只靠上下文会让每条登录日志
 * 的操作人都是 NULL，而"谁在什么时候登录"正是这类日志最核心的字段。</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    /** 单段摘要（入参 / 返回值）最多保留的字符数，两段加起来仍远小于 detail 列宽 1000 */
    private static final int PREVIEW_MAX_LENGTH = 300;

    /**
     * 敏感字段匹配：字段名里出现这些词就直接把值替换成 {@code ***}。
     *
     * <p>按"名字包含"而不是精确相等，是为了覆盖 {@code oldPassword}、{@code refreshToken}
     * 这类衍生字段——漏掉一个就等于脱敏失效。</p>
     *
     * <p>值的部分写成 {@code (?:[^"\\]|\\.)*} 而不是 {@code [^"]*}：JSON 里的引号会被转义成
     * {@code \"}，用后者遇到含引号的密码会提前截断、匹配失败，明文就原样落库了。</p>
     */
    private static final Pattern SENSITIVE_FIELD = Pattern.compile(
            "\"([^\"]*(?:password|passwd|token|secret|credential|authorization)[^\"]*)\"\\s*:\\s*\"(?:[^\"\\\\]|\\\\.)*\"",
            Pattern.CASE_INSENSITIVE);

    private final OperationLogService operationLogService;
    private final JsonUtils jsonUtils;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long startNanos = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            safeRecord(joinPoint, operationLog, startNanos, resolveUserId(result), null, result);
            return result;
        } catch (Throwable ex) {
            // 失败也要留痕：连续失败的登录日志是发现爆破的唯一线索
            safeRecord(joinPoint, operationLog, startNanos, UserContext.getUserId(), ex, null);
            throw ex;
        }
    }

    /** 切面的日志逻辑整体兜底：这里再抛异常会把成功的业务变成 500 */
    private void safeRecord(ProceedingJoinPoint joinPoint, OperationLog annotation, long startNanos,
                            Long userId, Throwable error, Object result) {
        try {
            String detail = buildDetail(joinPoint, annotation, startNanos, error, result);
            operationLogService.record(userId, annotation.action(), resolveTarget(joinPoint, annotation),
                    currentIp(), detail);
        } catch (Exception ex) {
            log.warn("操作日志记录失败，已忽略: action={}, cause={}", annotation.action(), ex.getMessage());
        }
    }

    private String buildDetail(ProceedingJoinPoint joinPoint, OperationLog annotation,
                               long startNanos, Throwable error, Object result) {
        StringBuilder detail = new StringBuilder(128);
        if (annotation.recordArgs()) {
            String args = previewArgs(joinPoint.getArgs());
            if (!args.isEmpty()) {
                detail.append("入参=").append(args).append("; ");
            }
        }
        if (error == null) {
            detail.append("结果=SUCCESS");
            Object body = unwrapBody(result);
            if (annotation.recordResult() && body != null) {
                detail.append("; 返回=").append(preview(maskSensitive(toJson(body))));
            }
        } else {
            detail.append("结果=FAIL");
            String message = error.getMessage();
            if (message != null && !message.isBlank()) {
                detail.append('(').append(preview(maskSensitive(message))).append(')');
            }
        }
        detail.append("; 耗时=").append((System.nanoTime() - startNanos) / 1_000_000).append("ms");
        return detail.toString();
    }

    /**
     * 入参预览：只序列化"能安全序列化"的参数。
     *
     * <p>文件流、请求/响应对象既没有 JSON 形态，序列化还可能直接读空请求体，
     * 所以按类型跳过而不是指望 Jackson 报错。</p>
     */
    private String previewArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> loggable = new ArrayList<>(args.length);
        for (Object arg : args) {
            if (arg == null || isNonSerializable(arg)) {
                continue;
            }
            loggable.add(arg);
        }
        if (loggable.isEmpty()) {
            return "";
        }
        return preview(maskSensitive(toJson(loggable)));
    }

    private boolean isNonSerializable(Object arg) {
        return arg instanceof ServletRequest
                || arg instanceof ServletResponse
                || arg instanceof MultipartFile
                || arg instanceof InputStream
                || arg instanceof OutputStream;
    }

    private String toJson(Object value) {
        try {
            return jsonUtils.toJson(value);
        } catch (RuntimeException ex) {
            // Jackson 3 的异常是非受检的；序列化失败不该影响业务，用占位符代替
            return "<无法序列化:" + value.getClass().getSimpleName() + ">";
        }
    }

    /** 正则替换：保留字段名，值统一变 {@code ***} */
    private String maskSensitive(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return SENSITIVE_FIELD.matcher(text).replaceAll("\"$1\":\"***\"");
    }

    private String preview(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() > PREVIEW_MAX_LENGTH
                ? trimmed.substring(0, PREVIEW_MAX_LENGTH) + "..."
                : trimmed;
    }

    private String resolveTarget(ProceedingJoinPoint joinPoint, OperationLog annotation) {
        if (!annotation.target().isBlank()) {
            return annotation.target().trim();
        }
        return joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "#" + joinPoint.getSignature().getName();
    }

    /**
     * 操作人解析：先取上下文，登录场景再从响应回填。
     *
     * <p>登录接口在 Spring Security 过滤器链里是匿名的，{@code UserContext} 为空；
     * 此时令牌已经签发成功，响应体里的 {@code user.id} 就是唯一的操作人来源。</p>
     *
     * <p>要穿过 {@code ResponseEntity} 这一层：Controller 返回的是
     * {@code ResponseEntity<Result<LoginVO>>}，只看顶层类型永远匹配不到 {@link LoginVO}，
     * 结果就是登录日志的 {@code user_id} 恒为 NULL——这条日志最该有操作人，却恰好丢在这里。</p>
     */
    private Long resolveUserId(Object result) {
        Long userId = UserContext.getUserId();
        if (userId != null) {
            return userId;
        }
        Object body = unwrapBody(result);
        if (body instanceof Result<?> payload
                && payload.getData() instanceof LoginVO loginVO
                && loginVO.getUser() != null) {
            return loginVO.getUser().getId();
        }
        return null;
    }

    /**
     * 剥掉 {@code ResponseEntity} 外壳取响应体。
     *
     * <p>直接序列化 {@code ResponseEntity} 会把状态码、响应头一起写进 detail，
     * 既长又容易带出 {@code Set-Cookie} 之类的敏感头；只取 body 才是调用方看到的东西。</p>
     */
    private Object unwrapBody(Object result) {
        if (result instanceof ResponseEntity<?> response) {
            return response.getBody();
        }
        return result;
    }

    private String currentIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            return RequestUtils.clientIp(request);
        }
        return "";
    }
}
