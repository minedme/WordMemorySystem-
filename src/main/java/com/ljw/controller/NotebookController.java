package com.ljw.controller;

import com.ljw.common.result.PageResult;
import com.ljw.common.result.Result;
import com.ljw.dto.AddNotebookCommand;
import com.ljw.dto.NotebookQuery;
import com.ljw.service.NotebookService;
import com.ljw.vo.NotebookItemVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 生词本接口（#30-#32）。
 *
 * <p>路径固定在 {@code /api/users/me/notebook}：操作对象永远是当前登录用户，
 * 没有可注入的 userId，越权问题在设计上就不存在。</p>
 *
 * <p>添加与移除都幂等——重复收藏返回 201（不是 409），移除不存在的词返回 204（不是 404）。
 * 前端因此可以放心地"点了就发"，不必先查状态。</p>
 */
@RestController
@RequestMapping("/api/users/me/notebook")
@RequiredArgsConstructor
public class NotebookController {

    private final NotebookService notebookService;

    /** 分页列表：按加入时间倒序，支持拼写/释义关键字与来源过滤 */
    @GetMapping
    public Result<PageResult<NotebookItemVO>> list(NotebookQuery query) {
        return Result.ok(notebookService.list(query));
    }

    /**
     * 收藏单词。
     *
     * <p>201 表示"这个词现在在你的本子里"，不区分本次是新加的还是本来就有——
     * 客户端不需要知道，也不该因为"重复"而弹错误提示。</p>
     */
    @PostMapping("/words")
    public ResponseEntity<Result<Void>> add(@RequestBody @Valid AddNotebookCommand command) {
        notebookService.add(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok());
    }

    /** 移出生词本：幂等，本来就没有也返回 204 */
    @DeleteMapping("/words/{wordId}")
    public ResponseEntity<Void> remove(@PathVariable Long wordId) {
        notebookService.remove(wordId);
        return ResponseEntity.noContent().build();
    }
}
