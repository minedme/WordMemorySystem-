package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.dto.CreateQuizCommand;
import com.ljw.dto.GradeQuizCommand;
import com.ljw.dto.SubmitQuizCommand;
import com.ljw.service.QuizSessionService;
import com.ljw.vo.QuizGradeVO;
import com.ljw.vo.QuizResultVO;
import com.ljw.vo.QuizVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试会话接口（#26-#27）。
 *
 * <p>出题与交卷都是 POST：出题虽然"读"语义，但要落 Redis 会话并消耗随机性，
 * 用 GET 会被浏览器/代理缓存，导致两个用户拿到同一套题。</p>
 */
@RestController
@RequestMapping("/api/quiz-sessions")
@RequiredArgsConstructor
public class QuizSessionController {

    private final QuizSessionService quizSessionService;

    /** 创建测试会话：三种题型随机出题 */
    @PostMapping
    public Result<QuizVO> create(@RequestBody @Valid CreateQuizCommand command) {
        return Result.ok(quizSessionService.create(command));
    }

    /**
     * 单题判分：作答即时反馈。
     *
     * <p>用 POST 是因为要带答案，且语义上是"对这道题做一次判定"而非读取某个稳定资源；
     * 该接口不写库、不消耗会话，刷新重答也不影响最终成绩（成绩以交卷为准）。</p>
     */
    @PostMapping("/{sessionId}/gradings")
    public Result<QuizGradeVO> grade(@PathVariable String sessionId,
                                     @RequestBody @Valid GradeQuizCommand command) {
        return Result.ok(quizSessionService.grade(sessionId, command));
    }

    /** 交卷：一次性提交全部答案，返回逐题明细 */
    @PostMapping("/{sessionId}/answers")
    public Result<QuizResultVO> submit(@PathVariable String sessionId,
                                       @RequestBody @Valid SubmitQuizCommand command) {
        return Result.ok(quizSessionService.submit(sessionId, command));
    }
}
