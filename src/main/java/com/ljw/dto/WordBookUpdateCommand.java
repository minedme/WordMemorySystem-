package com.ljw.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改词书入参（{@code PUT /api/word-books/{id}}，仅 ADMIN）。
 *
 * <p>PUT 语义是<b>整体替换</b>：未传的可选字段会被置空，不做"只改传了的字段"的
 * 部分更新——部分更新的歧义（传 null 是"清空"还是"不改"）远大于便利性。</p>
 */
@Data
public class WordBookUpdateCommand {

    @NotBlank(message = "词书名称不能为空")
    @Size(max = 64, message = "词书名称不能超过 64 个字符")
    private String name;

    @NotBlank(message = "分类不能为空")
    @Pattern(regexp = "^(CET4|CET6|KY|IELTS|TOEFL|GRE)$",
            message = "分类只能是 CET4、CET6、KY、IELTS、TOEFL、GRE 之一")
    private String category;

    @Size(max = 500, message = "简介不能超过 500 个字符")
    private String description;

    @Size(max = 255, message = "封面地址不能超过 255 个字符")
    private String cover;

    /** 是否公开，null 按 true 处理 */
    private Boolean isPublic;
}
