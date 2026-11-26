package com.ljw.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 收藏入参（{@code POST /api/users/me/notebook/words}）。
 *
 * <p>{@code source} 不由前端传：手动收藏固定为 {@code MANUAL}，
 * 否则用户可以自己声称"这条是答错收录的"，数据口径就乱了。</p>
 */
@Data
public class AddNotebookCommand {

    @NotNull(message = "wordId 不能为空")
    private Long wordId;
}
