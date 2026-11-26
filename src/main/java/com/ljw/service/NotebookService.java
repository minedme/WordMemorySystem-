package com.ljw.service;

import com.ljw.common.result.PageResult;
import com.ljw.dto.AddNotebookCommand;
import com.ljw.dto.NotebookQuery;
import com.ljw.vo.NotebookItemVO;

/**
 * 生词本服务：分页列表、手动收藏、移除，以及答错自动收录。
 *
 * <p>三个写操作都是<b>幂等</b>的：重复收藏返回成功（不是 409），移除不存在的词返回成功（不是 404）。
 * 理由是"收藏"这个动作的语义是"让它在我本子里"，重复执行一次并不会让结果变错。</p>
 */
public interface NotebookService {

    /** 分页查询当前用户的生词本 */
    PageResult<NotebookItemVO> list(NotebookQuery query);

    /** 手动收藏一个单词，已收藏视为成功 */
    void add(AddNotebookCommand command);

    /** 从生词本移除，本来就没有也视为成功 */
    void remove(Long wordId);

    /**
     * 答错自动收录（内部调用，不对外暴露接口）。
     *
     * <p>由提交答案链路调用，{@code source=FORGOTTEN}。已存在时保持原有来源不变——
     * 用户先手动收藏、后来答错，不该把来源改写成"答错收录"。</p>
     */
    void collectForgotten(Long userId, Long wordId);
}
