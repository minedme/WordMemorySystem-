package com.ljw.controller;

import com.ljw.common.result.PageResult;
import com.ljw.common.result.Result;
import com.ljw.dto.WordQuery;
import com.ljw.service.WordService;
import com.ljw.vo.WordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 单词检索接口（#17）。
 *
 * <p>仅管理员：该接口支持"释义包含"匹配，走的是 TEXT 全表过滤，
 * 对游客开放等于给了任意人一个慢查询入口。学员拿词只走学习会话。</p>
 */
@RestController
@RequestMapping("/api/words")
@RequiredArgsConstructor
public class WordController {

    private final WordService wordService;

    /** 单词检索：拼写前缀或释义关键字 */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<PageResult<WordVO>> search(WordQuery query) {
        return Result.ok(wordService.search(query));
    }
}
