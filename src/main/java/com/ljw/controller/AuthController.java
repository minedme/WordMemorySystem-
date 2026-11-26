package com.ljw.controller;

import com.ljw.common.annotation.OperationLog;
import com.ljw.common.result.Result;
import com.ljw.config.JwtProperties;
import com.ljw.dto.LoginCommand;
import com.ljw.service.AuthService;
import com.ljw.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * 认证接口：登录（签发令牌）、登出（令牌进黑名单）。
 *
 * <p>登录建模为"创建令牌资源"：{@code POST /api/auth/tokens}，
 * 登出为"删除当前令牌"：{@code DELETE /api/auth/tokens/current}。
 * 这样接口里不出现 {@code /login}、{@code /logout} 这类动词路径。</p>
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtProperties jwtProperties;

    /**
     * 登录：201 Created。
     *
     * <p>Location 指向 {@code /api/users/me}——新建的"会话"没有独立地址，
     * 用令牌能访问到的身份资源作为定位，既满足 201 必须带 Location 的约定，
     * 也方便前端登录后直接拉取资料。</p>
     *
     * <p>登录成功与失败都会落 {@code sys_log}（成功记操作人，失败记异常原因），
     * 但<b>不记录返回值</b>——响应体里的 JWT 一旦入库，等于把凭据抄进了审计表。</p>
     */
    @PostMapping("/tokens")
    @OperationLog(action = "LOGIN", recordArgs = true)
    public ResponseEntity<Result<LoginVO>> login(@RequestBody @Valid LoginCommand command) {
        LoginVO loginVO = authService.login(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/users/me"))
                .body(Result.ok(loginVO));
    }

    /** 登出：204 无 body。令牌本身已失效时同样返回 204（幂等） */
    @DeleteMapping("/tokens/current")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String header = request.getHeader(jwtProperties.getHeader());
        if (header != null && header.startsWith(jwtProperties.getPrefix())) {
            String token = header.substring(jwtProperties.getPrefix().length()).trim();
            authService.logout(token);
        }
        return ResponseEntity.noContent().build();
    }
}
