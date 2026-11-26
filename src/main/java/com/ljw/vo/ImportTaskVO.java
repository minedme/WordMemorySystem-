package com.ljw.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 导入任务受理结果（{@code POST /api/word-import-tasks} 的 202 响应体）。
 *
 * <p>只回 {@code taskId} 与当前状态：解析与入库都在后台线程执行，
 * 前端拿到 ID 后按 1 秒间隔轮询 {@link ImportProgressVO}。</p>
 */
@Data
@Builder
public class ImportTaskVO {

    /** 任务 ID，即轮询用的标识 */
    private String taskId;

    /** 状态码：QUEUED / RUNNING / SUCCESS / PARTIAL / FAILED */
    private String status;

    /** 状态中文描述，可直接展示 */
    private String statusDesc;

    /** true 表示命中幂等键，返回的是 24 小时内已提交过的同一任务 */
    private boolean reused;
}
