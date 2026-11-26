package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.dto.CreateSessionCommand;
import com.ljw.dto.SubmitAnswerCommand;
import com.ljw.service.StudySessionService;
import com.ljw.vo.AnswerResultVO;
import com.ljw.vo.SessionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学习会话接口（#23-#25）。
 *
 * <p>创建会话返回 <b>200 而非 201</b>：会话是 Redis 里的临时对象、
 * 2 小时后自动消失，没有可长期定位的 URI，给 201 + Location 会误导客户端当作资源。</p>
 *
 * <p>额度用尽时也是 200，只是 {@code cards} 为空 —— 前端据此提示"今日已学完"。</p>
 */
@RestController
@RequestMapping("/api/study-sessions")
@RequiredArgsConstructor
public class StudySessionController {

    private final StudySessionService studySessionService;

    /** 创建会话：按每日额度取新词或到期复习词 */
    @PostMapping
    public Result<SessionVO> create(@RequestBody @Valid CreateSessionCommand command) {
        return Result.ok(studySessionService.create(command));
    }

    /** 查询会话：断线重连后恢复 */
    @GetMapping("/{sessionId}")
    public Result<SessionVO> get(@PathVariable String sessionId) {
        return Result.ok(studySessionService.get(sessionId));
    }

    /** 提交答案：SM-2 计算并更新进度 */
    @PostMapping("/{sessionId}/answers")
    public Result<AnswerResultVO> answer(@PathVariable String sessionId,
                                         @RequestBody @Valid SubmitAnswerCommand command) {
        return Result.ok(studySessionService.answer(sessionId, command));
    }
}
