package com.ljw.service;

import com.ljw.vo.ImportProgressVO;
import com.ljw.vo.ImportTaskVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 词库导入服务：文件校验、幂等、异步解析、批量 UPSERT、进度上报。
 *
 * <p>【强制】解析与入库<b>不得</b>在请求线程执行：万词文件要跑几十秒，
 * 占着 Tomcat 线程会让整个服务假死。提交只做校验 + 落进度 + 丢线程池。</p>
 *
 * <p>进度存 Redis（{@code import:progress:{taskId}}），24 小时过期；
 * 单实例部署下不需要任务表，上多实例前应改为数据库抢占式调度。</p>
 */
public interface WordImportService {

    /**
     * 提交导入任务。
     *
     * @param file   仅 .csv / .json，≤ 20MB，必须 UTF-8（容忍 BOM）
     * @param bookId 目标词书，null 表示只入词库不建关联
     * @return 任务受理结果（202）；24 小时内同文件同操作人重复提交返回同一 taskId
     */
    ImportTaskVO submit(MultipartFile file, Long bookId);

    /** 查询导入进度；任务不存在或已过期返回 404 */
    ImportProgressVO progress(String taskId);
}
