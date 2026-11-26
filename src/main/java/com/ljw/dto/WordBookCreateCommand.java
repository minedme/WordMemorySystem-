package com.ljw.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建词书入参（{@code POST /api/word-books}，仅 ADMIN）。
 *
 * <p>【强制】不含 {@code wordCount}、{@code createdBy}、{@code isDeleted}：
 * 词数由关联表推导，创建人取自当前登录人，逻辑删除只走 DELETE 接口。</p>
 */
@Data
public class WordBookCreateCommand {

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

    /** 是否公开，null 按 true 处理（学习类词书默认对游客可见） */
    private Boolean isPublic;
}
