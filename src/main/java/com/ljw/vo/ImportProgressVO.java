package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 导入进度出参（{@code GET /api/word-import-tasks/{taskId}}）。
 *
 * <p>前端轮询到 {@code SUCCESS} / {@code PARTIAL} / {@code FAILED} 即停止。
 * {@code PARTIAL} 时 {@code messages} 里给出最多 3 条坏行摘要（行号 + 原因），
 * 完整失败清单不返回——万行文件全错时响应体会撑爆。</p>
 */
@Data
@Builder
public class ImportProgressVO {

    /** 任务 ID */
    private String taskId;

    /** 状态码 */
    private String status;

    /** 状态中文描述 */
    private String statusDesc;

    /** 源文件名 */
    private String fileName;

    /** 目标词书 ID，null 表示只入词库不关联词书 */
    private Long bookId;

    /** 解析出的有效数据行总数（不含坏行） */
    private int total;

    /** 已处理行数，用于算进度百分比 */
    private int processed;

    /** 新增单词数 */
    private int inserted;

    /** 更新单词数（拼写已存在） */
    private int updated;

    /** 失败行数 */
    private int failed;

    /** 失败摘要，最多 3 条 */
    private List<String> messages;

    /** 受理时间 */
    private LocalDateTime createdAt;

    /** 结束时间，未结束为 null */
    private LocalDateTime finishedAt;
}
