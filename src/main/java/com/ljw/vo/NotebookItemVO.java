package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 生词本条目：单词信息 + 来源 + 加入时间。
 *
 * <p><b>必须保留无参构造</b>：这个 VO 由 MyBatis 直接映射（{@code selectPage}），
 * 只有 {@code @Builder} 时没有默认构造，MyBatis 反射实例化会失败。</p>
 *
 * <p>字段刻意只到"能展示一张卡片"为止，不返回例句：
 * 生词本列表通常几十上百条，带上例句会让响应体翻倍，而列表卡片不展示例句。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotebookItemVO {

    /** 单词 ID（移除接口用它定位） */
    private Long wordId;

    /** 拼写 */
    private String spelling;

    /** 英式音标 */
    private String phoneticUk;

    /** 美式音标 */
    private String phoneticUs;

    /** 中文释义 */
    private String definition;

    /** 来源：MANUAL 手动收藏 / FORGOTTEN 答错收录 */
    private String source;

    /** 来源中文描述，Service 侧按枚举补齐 */
    private String sourceDesc;

    /** 加入时间 */
    private LocalDateTime addedAt;
}
