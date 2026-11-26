package com.ljw.service;

import com.ljw.dto.CreateQuizCommand;
import com.ljw.dto.GradeQuizCommand;
import com.ljw.dto.SubmitQuizCommand;
import com.ljw.vo.QuizGradeVO;
import com.ljw.vo.QuizResultVO;
import com.ljw.vo.QuizVO;

/**
 * 测试会话服务：随机出题（三种题型）与交卷判分。
 *
 * <p>与学习会话的关键差别：<b>测试只写 {@code quiz_record}，不动 {@code user_word_progress}、
 * 不动复习队列</b>。答错一个已掌握的词不该把它打回复习队列——测试是检验，不是学习。</p>
 */
public interface QuizSessionService {

    /** 创建测试会话：只从该用户在该词书里已学过的词中随机出题 */
    QuizVO create(CreateQuizCommand command);

    /**
     * 单题判分：只读会话，不写流水。
     *
     * <p>前端点下选项立刻调用，拿到对错与每个选项的归属单词/释义。
     * 真正的成绩仍以 {@link #submit} 为准——判分可以被反复调用，
     * 不能作为计分依据，否则刷新页面重答一次就能刷高正确率。</p>
     */
    QuizGradeVO grade(String sessionId, GradeQuizCommand command);

    /** 交卷：一次性判分、批量写流水、返回逐题明细 */
    QuizResultVO submit(String sessionId, SubmitQuizCommand command);
}
