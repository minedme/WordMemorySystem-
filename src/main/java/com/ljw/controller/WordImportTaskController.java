package com.ljw.controller;

import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.common.result.Result;
import com.ljw.service.WordImportService;
import com.ljw.vo.ImportProgressVO;
import com.ljw.vo.ImportTaskVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 词库导入接口（#15-#16），整类仅管理员可用。
 *
 * <p>提交返回 <b>202 Accepted</b>：解析与入库在后台线程执行，
 * 客户端拿 taskId 轮询进度，不能把 20MB 文件的处理挂在请求线程上。</p>
 */
@RestController
@RequestMapping("/api/word-import-tasks")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class WordImportTaskController {

    private final WordImportService wordImportService;

    /**
     * 提交导入任务。
     *
     * @param file   仅 .csv / .json，≤ 20MB，UTF-8
     * @param bookId 可选，指定则导入后自动并入该词书
     */
    @PostMapping
    public ResponseEntity<Result<ImportTaskVO>> submit(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) Long bookId) {
        ImportTaskVO task = wordImportService.submit(file, bookId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Result.ok(task));
    }

    /** 查询导入进度：终态为 SUCCESS / PARTIAL / FAILED */
    @GetMapping("/{taskId}")
    public Result<ImportProgressVO> progress(@PathVariable String taskId) {
        ImportProgressVO progress = wordImportService.progress(taskId);
        if (progress == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "导入任务不存在或已过期");
        }
        return Result.ok(progress);
    }
}
