package com.ljw.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 创建学习会话入参（{@code POST /api/study-sessions}）。
 *
 * <p>{@code limit} 可以不传：不传就按计划里的每日额度取，
 * 传了也只能在额度内被截断——前端不能靠传大数绕过每日上限。</p>
 */
@Data
public class CreateSessionCommand {

    @NotBlank(message = "会话类型不能为空")
    @Pattern(regexp = "^(NEW|REVIEW|RANDOM)$", message = "会话类型只能是 NEW、REVIEW 或 RANDOM")
    private String type;

    /** 本次想取多少个词，null 表示用计划额度 */
    @Min(value = 1, message = "limit 至少为 1")
    @Max(value = 500, message = "limit 不能超过 500")
    private Integer limit;
}
