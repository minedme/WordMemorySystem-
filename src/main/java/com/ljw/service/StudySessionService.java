package com.ljw.service;

import com.ljw.dto.CreateSessionCommand;
import com.ljw.dto.SubmitAnswerCommand;
import com.ljw.vo.AnswerResultVO;
import com.ljw.vo.SessionVO;

/**
 * 学习会话服务：取词建会话、断线恢复、提交答案。
 *
 * <p>会话本体存 Redis（{@code study:session:{id}}，TTL 2 小时），
 * 只存"归属人 + 类型 + 本次单词 ID"，单词内容与进度每次现查——
 * 存快照会导致用户中途在别的端复习了同一个词，回来看到的进度是旧的。</p>
 */
public interface StudySessionService {

    /** 创建会话；额度用尽返回空卡片列表（不抛 404） */
    SessionVO create(CreateSessionCommand command);

    /** 查询会话，断线重连用；不存在或过期 404，非本人 403 */
    SessionVO get(String sessionId);

    /** 提交答案：SM-2 计算 → UPSERT 进度 → 写流水 → 写复习队列 */
    AnswerResultVO answer(String sessionId, SubmitAnswerCommand command);
}
