package com.ljw.security;

import com.ljw.common.exception.ResultCode;
import com.ljw.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 无权限处理器：403 + 40301。
 *
 * <p>与 401 分清：401 是"身份不可用"（前端跳登录），403 是"身份有效但没权限"
 * （前端只提示，不跳转）。混用会导致普通用户点错菜单就被踢下线。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        log.warn("无权限访问: {} {}", request.getMethod(), request.getRequestURI());
        response.setStatus(ResultCode.FORBIDDEN.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(jsonMapper.writeValueAsString(Result.fail(ResultCode.FORBIDDEN)));
    }
}
