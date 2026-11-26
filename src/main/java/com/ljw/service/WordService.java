package com.ljw.service;

import com.ljw.common.result.PageResult;
import com.ljw.dto.WordQuery;
import com.ljw.vo.WordVO;

import java.util.List;

/**
 * 单词服务：分页检索 + 按 ID 批量取词。
 *
 * <p>批量取词单独暴露，是为了让学习/复习/测试模块统一走"一次 IN 查完"，
 * 而不是各自在循环里查库。</p>
 */
public interface WordService {

    /** 全局检索：拼写前缀或释义包含，仅管理员可用 */
    PageResult<WordVO> search(WordQuery query);

    /** 按 ID 批量取词，调用方保证 ids 非空；返回顺序不保证与入参一致 */
    List<WordVO> listByIds(List<Long> ids);
}
