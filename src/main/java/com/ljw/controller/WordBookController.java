package com.ljw.controller;

import com.ljw.common.annotation.OperationLog;
import com.ljw.common.result.PageResult;
import com.ljw.common.result.Result;
import com.ljw.dto.AddWordsCommand;
import com.ljw.dto.WordBookCreateCommand;
import com.ljw.dto.WordBookQuery;
import com.ljw.dto.WordBookUpdateCommand;
import com.ljw.service.WordBookService;
import com.ljw.vo.AddWordsResultVO;
import com.ljw.vo.WordBookVO;
import com.ljw.vo.WordVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;

/**
 * 词书接口：公开列表/详情/词书内单词分页（#7-#9），管理员侧增删改与关联维护（#10-#14）。
 *
 * <p>读接口不加 {@code @PreAuthorize}——游客也能浏览公开词书，
 * 可见性由 Service 依据"是否管理员 + is_public"判断，控制器不重复鉴权逻辑。</p>
 */
@RestController
@RequestMapping("/api/word-books")
@RequiredArgsConstructor
public class WordBookController {

    private final WordBookService wordBookService;

    /** 词书列表：游客与普通用户只看公开词书，管理员看全部 */
    @GetMapping
    public Result<PageResult<WordBookVO>> list(WordBookQuery query) {
        return Result.ok(wordBookService.list(query));
    }

    /** 词书详情 */
    @GetMapping("/{id}")
    public Result<WordBookVO> detail(@PathVariable Long id) {
        return Result.ok(wordBookService.detail(id));
    }

    /** 词书内单词分页，按 sort_no 升序 */
    @GetMapping("/{id}/words")
    public Result<PageResult<WordVO>> words(@PathVariable Long id,
                                            @RequestParam(required = false) Integer page,
                                            @RequestParam(required = false) Integer size) {
        return Result.ok(wordBookService.words(id, page, size));
    }

    /**
     * 新建词书：201 + Location 指向新资源。
     *
     * <p>落一条 {@code BOOK_CREATE} 操作日志：{@code target} 固定为 {@code word_book}
     * （不拼 ID，否则筛选框里会出现无穷多种取值），新 ID 由 {@code recordResult} 带进 detail。</p>
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @OperationLog(action = "BOOK_CREATE", target = "word_book", recordResult = true)
    public ResponseEntity<Result<Map<String, Long>>> create(@RequestBody @Valid WordBookCreateCommand command) {
        Long id = wordBookService.create(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/word-books/" + id))
                .body(Result.ok(Map.of("id", id)));
    }

    /** 修改词书（整体替换） */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<WordBookVO> update(@PathVariable Long id,
                                     @RequestBody @Valid WordBookUpdateCommand command) {
        return Result.ok(wordBookService.update(id, command));
    }

    /** 删除词书：逻辑删除，204 无 body */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        wordBookService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** 批量加词：已关联的静默跳过，返回新增/跳过计数 */
    @PostMapping("/{id}/words")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<AddWordsResultVO> addWords(@PathVariable Long id,
                                             @RequestBody @Valid AddWordsCommand command) {
        return Result.ok(wordBookService.addWords(id, command));
    }

    /** 移除关联：幂等，本来没关联也返回 204 */
    @DeleteMapping("/{id}/words/{wordId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeWord(@PathVariable Long id, @PathVariable Long wordId) {
        wordBookService.removeWord(id, wordId);
        return ResponseEntity.noContent().build();
    }
}
