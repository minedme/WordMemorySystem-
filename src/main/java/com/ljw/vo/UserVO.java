package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息出参。
 *
 * <p>只暴露前端需要的字段：<b>不含</b> {@code password}、{@code tokenVersion}、
 * {@code deleted}——这类字段一旦出现在响应里，早晚被前端拿去用。</p>
 *
 * <p>{@code id} 为 Long，由 JacksonConfig 统一序列化为字符串，避免前端精度丢失。</p>
 */
@Data
@Builder
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    private String role;

    private LocalDateTime gmtCreate;
}
