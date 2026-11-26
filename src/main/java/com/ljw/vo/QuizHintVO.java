package com.ljw.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 拼写题的提示项。
 *
 * <p>拼写题没有选项可比对，只给中文释义等于要人凭空回忆整个词形。
 * 这里按"从弱到强"给出多条提示，前端默认只显示音标，其余由用户按需点开——
 * 一次性全铺开（尤其例句）等于直接把答案写在题干上。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizHintVO {

    /** 提示类型：PHONETIC 音标 / INITIAL 首字母 / LENGTH 字母数 / EXAMPLE 例句 */
    private String key;

    /** 展示名：音标、首字母… */
    private String label;

    /** 提示内容，已格式化好（音标带斜杠，英美不同则并列） */
    private String value;
}
