package com.ljw.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 创建测试会话入参（{@code POST /api/quiz-sessions}）。
 *
 * <p>题量上限 50：出题用的是 {@code ORDER BY RAND()}，题量放大等于让数据库随机排序更大的集合。</p>
 */
@Data
public class CreateQuizCommand {

    @NotBlank(message = "题型不能为空")
    @Pattern(regexp = "^(EN_TO_CN|CN_TO_EN|SPELLING)$",
            message = "题型只能是 EN_TO_CN、CN_TO_EN、SPELLING")
    private String type;

    /** 题量，null 按 10 题 */
    @Min(value = 1, message = "题量至少为 1")
    @Max(value = 50, message = "单次测试最多 50 题")
    private Integer count;
}
