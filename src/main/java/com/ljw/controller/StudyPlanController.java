package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.dto.CreatePlanCommand;
import com.ljw.dto.UpdatePlanCommand;
import com.ljw.service.StudyPlanService;
import com.ljw.vo.PlanProgressVO;
import com.ljw.vo.StudyPlanVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;

/**
 * 学习计划接口（#18-#22）。
 *
 * <p>两个路径前缀（{@code /api/users/me/study-plan} 与 {@code /api/study-plans}）都属于
 * "当前用户的计划"这一资源，因此不在类上标注 {@code @RequestMapping}，
 * 方法上写完整路径——按 REST 的资源层级，前者是"我"的子资源，后者是集合资源。</p>
 *
 * <p>用户 ID 一律从 {@code UserContext} 取，路径里只出现计划 ID，且 Service 会校验归属。</p>
 */
@RestController
@RequiredArgsConstructor
public class StudyPlanController {

    private final StudyPlanService studyPlanService;

    /** 当前进行中的计划；没有返回 404，前端据此引导创建 */
    @GetMapping("/api/users/me/study-plan")
    public Result<StudyPlanVO> myActive() {
        return Result.ok(studyPlanService.myActive());
    }

    /** 创建计划：201 + Location */
    @PostMapping("/api/study-plans")
    public ResponseEntity<Result<Map<String, Long>>> create(@RequestBody @Valid CreatePlanCommand command) {
        Long id = studyPlanService.create(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/study-plans/" + id))
                .body(Result.ok(Map.of("id", id)));
    }

    /** 修改每日限额 */
    @PutMapping("/api/study-plans/{id}")
    public Result<StudyPlanVO> update(@PathVariable Long id,
                                      @RequestBody @Valid UpdatePlanCommand command) {
        return Result.ok(studyPlanService.update(id, command));
    }

    /** 结束计划：204，无 body；已结束也返回 204（幂等） */
    @DeleteMapping("/api/study-plans/{id}")
    public ResponseEntity<Void> finish(@PathVariable Long id) {
        studyPlanService.finish(id);
        return ResponseEntity.noContent().build();
    }

    /** 计划进度 */
    @GetMapping("/api/study-plans/{id}/progress")
    public Result<PlanProgressVO> progress(@PathVariable Long id) {
        return Result.ok(studyPlanService.progress(id));
    }
}
