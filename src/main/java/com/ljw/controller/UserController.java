package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.common.context.UserContext;
import com.ljw.dto.ChangePasswordCommand;
import com.ljw.dto.RegisterCommand;
import com.ljw.dto.UpdateProfileCommand;
import com.ljw.service.UserService;
import com.ljw.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;

/**
 * 用户端接口：注册、查/改本人资料、改密。
 *
 * <p>只做参数接收与状态码，业务全部在 {@link UserService}。
 * 【强制】用户 ID 一律从 {@link UserContext} 取，不接受路径或请求体传入，
 * 否则就是水平越权。</p>
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 注册：201 + Location 指向新用户资源 */
    @PostMapping
    public ResponseEntity<Result<Map<String, Long>>> register(@RequestBody @Valid RegisterCommand command) {
        Long userId = userService.register(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/users/" + userId))
                .body(Result.ok(Map.of("id", userId)));
    }

    /** 查询本人资料 */
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(userService.getProfile(UserContext.requireUserId()));
    }

    /** 修改昵称与头像 */
    @PatchMapping("/me")
    public Result<UserVO> updateMe(@RequestBody @Valid UpdateProfileCommand command) {
        return Result.ok(userService.updateProfile(UserContext.requireUserId(), command));
    }

    /** 修改密码：204，无 body；成功后需重新登录 */
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(@RequestBody @Valid ChangePasswordCommand command) {
        userService.changePassword(UserContext.requireUserId(), command);
        return ResponseEntity.noContent().build();
    }
}
