package com.ljw.service.impl;

import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.enums.QuizType;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.config.StudyProperties;
import com.ljw.dto.CreateQuizCommand;
import com.ljw.dto.GradeQuizCommand;
import com.ljw.dto.QuizPayload;
import com.ljw.dto.SubmitQuizCommand;
import com.ljw.entity.QuizRecord;
import com.ljw.entity.StudyPlan;
import com.ljw.entity.Word;
import com.ljw.mapper.QuizRecordMapper;
import com.ljw.mapper.StudyPlanMapper;
import com.ljw.mapper.UserWordProgressMapper;
import com.ljw.mapper.WordMapper;
import com.ljw.service.QuizSessionService;
import com.ljw.util.JsonUtils;
import com.ljw.vo.QuizGradeVO;
import com.ljw.vo.QuizHintVO;
import com.ljw.vo.QuizOptionVO;
import com.ljw.vo.QuizQuestionVO;
import com.ljw.vo.QuizResultVO;
import com.ljw.vo.QuizVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 测试会话实现。
 *
 * <p>出题只从"该用户已学过的词"里随机，正确答案与干扰项都来自同一批词：
 * 干扰项如果从全库随机，很容易出现同义/近义释义，选择题会变成猜谜。
 * 同批词里取干扰项，至少保证词与词之间是明显不同的。</p>
 *
 * <p>判分规则按文档 9.4：选择题比对 {@code wordId}（不比文案），
 * 拼写题忽略大小写与首尾空格。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuizSessionServiceImpl implements QuizSessionService {

    private static final String F_USER_ID = "userId";
    private static final String F_TYPE = "type";
    private static final String F_BOOK_ID = "bookId";
    private static final String F_PAYLOAD = "payload";
    private static final String F_CREATED_AT = "createdAt";

    /** 选择题的选项数 */
    private static final int OPTION_COUNT = 4;
    /** 默认题量 */
    private static final int DEFAULT_COUNT = 10;

    private final StudyPlanMapper studyPlanMapper;
    private final WordMapper wordMapper;
    private final UserWordProgressMapper progressMapper;
    private final QuizRecordMapper quizRecordMapper;
    private final StringRedisTemplate redisTemplate;
    private final JsonUtils jsonUtils;
    private final StudyProperties studyProperties;

    @Override
    public QuizVO create(CreateQuizCommand command) {
        Long userId = UserContext.requireUserId();
        QuizType type = QuizType.of(command.getType());

        StudyPlan plan = studyPlanMapper.selectActiveByUser(userId);
        if (plan == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "尚未创建学习计划");
        }
        int count = command.getCount() == null ? DEFAULT_COUNT : command.getCount();

        // 多取一些做干扰项池；ORDER BY RAND() 只作用在该用户已学的子集上
        List<Long> candidateIds = progressMapper.selectQuizCandidateWordIds(
                userId, plan.getBookId(), Math.max(count * 2, OPTION_COUNT * 2));
        if (candidateIds.isEmpty()) {
            throw new BusinessException(ResultCode.STATE_CONFLICT,
                    "该词书还没有学过的单词，先学几个再来测试");
        }

        List<Word> pool = wordMapper.selectByIds(candidateIds);
        if (type != QuizType.SPELLING && pool.size() < OPTION_COUNT) {
            throw new BusinessException(ResultCode.STATE_CONFLICT,
                    "已学单词不足 " + OPTION_COUNT + " 个，暂时无法生成选择题，可先做拼写题");
        }
        if (pool.isEmpty()) {
            throw new BusinessException(ResultCode.STATE_CONFLICT, "没有可测试的单词");
        }

        List<Word> targets = new ArrayList<>(pool);
        Collections.shuffle(targets);
        targets = targets.subList(0, Math.min(count, targets.size()));

        List<QuizPayload.Item> items = new ArrayList<>(targets.size());
        for (Word target : targets) {
            items.add(buildItem(type, target, pool));
        }

        String sessionId = UUID.randomUUID().toString().replace("-", "");
        QuizPayload payload = new QuizPayload();
        payload.setItems(items);

        Map<String, String> hash = new HashMap<>();
        hash.put(F_USER_ID, String.valueOf(userId));
        hash.put(F_TYPE, type.name());
        hash.put(F_BOOK_ID, String.valueOf(plan.getBookId()));
        hash.put(F_PAYLOAD, jsonUtils.toJson(payload));
        hash.put(F_CREATED_AT, LocalDateTime.now().toString());

        String key = RedisKeys.quizSession(sessionId);
        redisTemplate.opsForHash().putAll(key, hash);
        redisTemplate.expire(key, Duration.ofHours(studyProperties.getSessionTtlHours()));

        Map<Long, Word> poolById = new HashMap<>(pool.size() * 2);
        for (Word word : pool) {
            poolById.put(word.getId(), word);
        }

        List<QuizQuestionVO> questions = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            QuizPayload.Item item = items.get(i);
            List<QuizOptionVO> options = item.getOptions() == null ? List.of()
                    : item.getOptions().stream()
                    .map(o -> new QuizOptionVO(o.getWordId(), o.getText()))
                    .toList();
            questions.add(QuizQuestionVO.builder()
                    .index(i + 1)
                    .wordId(item.getWordId())
                    .quizType(item.getQuizType())
                    .prompt(item.getPrompt())
                    .options(options)
                    // 拼写题随题下发音标等线索：没有选项可选，光看释义不知道词形
                    .hints(type == QuizType.SPELLING
                            ? buildSpellingHints(poolById.get(item.getWordId()))
                            : null)
                    .build());
        }

        log.info("创建测试会话: sessionId={}, userId={}, type={}, 题数={}",
                sessionId, userId, type, items.size());
        return QuizVO.builder()
                .sessionId(sessionId)
                .type(type.name())
                .typeDesc(type.getDesc())
                .bookId(plan.getBookId())
                .questions(questions)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Override
    public QuizGradeVO grade(String sessionId, GradeQuizCommand command) {
        Long userId = UserContext.requireUserId();
        QuizPayload payload = loadOwnedPayload(sessionId, userId);

        QuizPayload.Item item = payload.getItems().stream()
                .filter(i -> i.getWordId().equals(command.getWordId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "该题目不属于本次测试"));

        String answer = command.getAnswer() == null ? "" : command.getAnswer();
        boolean correct = grade(item, answer);
        boolean spelling = QuizType.SPELLING.name().equals(item.getQuizType());

        // 目标词与全部选项一次取回：解析要回答"每个选项其实是谁"，
        // 逐条 selectById 在这里是 4 次往返
        Set<Long> ids = new LinkedHashSet<>();
        ids.add(item.getWordId());
        if (item.getOptions() != null) {
            item.getOptions().forEach(o -> ids.add(o.getWordId()));
        }
        Map<Long, Word> wordMap = wordMapper.selectByIds(new ArrayList<>(ids)).stream()
                .collect(Collectors.toMap(Word::getId, w -> w, (a, b) -> a));

        List<QuizGradeVO.OptionResult> optionResults = null;
        if (!spelling && item.getOptions() != null) {
            String chosen = answer.trim();
            optionResults = item.getOptions().stream()
                    .map(option -> {
                        Word word = wordMap.get(option.getWordId());
                        return QuizGradeVO.OptionResult.builder()
                                .wordId(option.getWordId())
                                .text(option.getText())
                                .spelling(word == null ? null : word.getSpelling())
                                .definition(word == null ? null : word.getDefinition())
                                .correct(option.getWordId().equals(item.getCorrectWordId()))
                                .chosen(String.valueOf(option.getWordId()).equals(chosen))
                                .build();
                    })
                    .toList();
        }

        return QuizGradeVO.builder()
                .wordId(item.getWordId())
                .quizType(item.getQuizType())
                .prompt(item.getPrompt())
                .userAnswer(answer)
                .correct(correct)
                .correctWordId(item.getCorrectWordId())
                .correctAnswer(item.getCorrectAnswer())
                .options(optionResults)
                .hints(spelling ? buildSpellingHints(wordMap.get(item.getWordId())) : null)
                .build();
    }

    @Override
    public QuizResultVO submit(String sessionId, SubmitQuizCommand command) {
        Long userId = UserContext.requireUserId();
        String key = RedisKeys.quizSession(sessionId);
        QuizPayload payload = loadOwnedPayload(sessionId, userId);
        Map<Long, String> submitted = new HashMap<>();
        for (SubmitQuizCommand.AnswerItem answer : command.getAnswers()) {
            submitted.put(answer.getWordId(), answer.getAnswer());
        }

        List<QuizRecord> records = new ArrayList<>(payload.getItems().size());
        List<QuizResultVO.Item> details = new ArrayList<>(payload.getItems().size());
        int correct = 0;

        for (QuizPayload.Item item : payload.getItems()) {
            String userAnswer = submitted.getOrDefault(item.getWordId(), "");
            boolean ok = grade(item, userAnswer);
            if (ok) {
                correct++;
            }
            // 未作答的也算错，保证 total 与出题数一致
            QuizRecord record = new QuizRecord();
            record.setUserId(userId);
            record.setWordId(item.getWordId());
            record.setSessionId(sessionId);
            record.setQuizType(item.getQuizType());
            record.setUserAnswer(truncate(userAnswer, 200));
            record.setIsCorrect(ok);
            records.add(record);

            details.add(QuizResultVO.Item.builder()
                    .wordId(item.getWordId())
                    .userAnswer(userAnswer)
                    .correct(ok)
                    .correctAnswer(item.getCorrectAnswer())
                    .build());
        }

        if (!records.isEmpty()) {
            quizRecordMapper.batchInsert(records);
        }

        // 交卷即消费：不删这个键，同一份试卷可以被反复提交，
        // 每提交一次就往 quiz_record 里灌一遍同批答题记录，正确率、趋势、保持率全被重复计数
        // （联调实测：4 题交两次，quiz_record 变成 8 条）。删除失败只告警，不影响已有结果返回。
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException ex) {
            log.warn("交卷后清理测验会话失败，可能出现重复统计: sessionId={}, cause={}",
                    sessionId, ex.getMessage());
        }

        int total = payload.getItems().size();
        int accuracy = total == 0 ? 0 : (int) Math.round(correct * 100.0 / total);
        log.info("提交测试: sessionId={}, userId={}, 正确 {}/{}", sessionId, userId, correct, total);

        return QuizResultVO.builder()
                .sessionId(sessionId)
                .total(total)
                .correct(correct)
                .accuracy(accuracy)
                .details(details)
                .build();
    }

    // ---------------- 出题与判分 ----------------

    /**
     * 读会话并校验属主。
     *
     * <p>判分与交卷共用：两处如果各写一遍，迟早出现"判分忘了校验属主"，
     * 别人拿到 sessionId 就能看答案。</p>
     */
    private QuizPayload loadOwnedPayload(String sessionId, Long userId) {
        Map<Object, Object> hash = redisTemplate.opsForHash()
                .entries(RedisKeys.quizSession(sessionId));
        if (hash.isEmpty()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "测试会话不存在或已过期");
        }
        Object owner = hash.get(F_USER_ID);
        if (owner == null || !owner.toString().equals(String.valueOf(userId))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该会话");
        }
        Object payload = hash.get(F_PAYLOAD);
        if (payload == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "测试会话数据已损坏");
        }
        return jsonUtils.fromJson(payload.toString(), QuizPayload.class);
    }

    /**
     * 拼写题提示。
     *
     * <p>顺序按"从弱到强"：音标最容易唤起记忆且不泄露词形；首字母和字母数是逐步收紧的线索；
     * 例句往往直接包含这个词，放最后，由用户自己决定要不要看。</p>
     */
    private List<QuizHintVO> buildSpellingHints(Word word) {
        if (word == null) {
            return List.of();
        }
        List<QuizHintVO> hints = new ArrayList<>(4);
        String uk = trimToEmpty(word.getPhoneticUk());
        String us = trimToEmpty(word.getPhoneticUs());
        if (!uk.isEmpty() || !us.isEmpty()) {
            String value = !uk.isEmpty() && !us.isEmpty() && !uk.equals(us)
                    ? "英 /" + uk + "/ · 美 /" + us + "/"
                    : "/" + (uk.isEmpty() ? us : uk) + "/";
            hints.add(new QuizHintVO("PHONETIC", "音标", value));
        }
        String spelling = trimToEmpty(word.getSpelling());
        if (!spelling.isEmpty()) {
            hints.add(new QuizHintVO("INITIAL", "首字母", spelling.substring(0, 1)));
            hints.add(new QuizHintVO("LENGTH", "字母数", String.valueOf(spelling.length())));
        }
        String exampleEn = trimToEmpty(word.getExampleEn());
        if (!exampleEn.isEmpty()) {
            String exampleCn = trimToEmpty(word.getExampleCn());
            hints.add(new QuizHintVO("EXAMPLE", "例句",
                    exampleCn.isEmpty() ? exampleEn : exampleEn + " / " + exampleCn));
        }
        return hints;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private QuizPayload.Item buildItem(QuizType type, Word target, List<Word> pool) {
        QuizPayload.Item item = new QuizPayload.Item();
        item.setWordId(target.getId());
        item.setQuizType(type.name());

        if (type == QuizType.SPELLING) {
            item.setPrompt(target.getDefinition());
            item.setOptions(List.of());
            item.setCorrectAnswer(target.getSpelling());
            return item;
        }

        boolean enToCn = type == QuizType.EN_TO_CN;
        item.setPrompt(enToCn ? target.getSpelling() : target.getDefinition());

        List<QuizPayload.Option> options = new ArrayList<>(OPTION_COUNT);
        options.add(new QuizPayload.Option(target.getId(), optionText(enToCn, target)));

        List<Word> others = new ArrayList<>(pool);
        others.removeIf(word -> word.getId().equals(target.getId()));
        Collections.shuffle(others);
        Set<Long> used = new HashSet<>();
        used.add(target.getId());
        for (Word other : others) {
            if (options.size() >= OPTION_COUNT) {
                break;
            }
            // 同一个选项文案出现两次会让题目有歧义，释义重复的词直接跳过
            String text = optionText(enToCn, other);
            if (!used.add(other.getId()) || text == null || text.isBlank()
                    || options.stream().anyMatch(o -> text.equals(o.getText()))) {
                continue;
            }
            options.add(new QuizPayload.Option(other.getId(), text));
        }
        Collections.shuffle(options);

        item.setOptions(options);
        item.setCorrectWordId(target.getId());
        item.setCorrectAnswer(optionText(enToCn, target));
        return item;
    }

    /** 英译中选项是释义，中译英选项是拼写 */
    private String optionText(boolean enToCn, Word word) {
        return enToCn ? word.getDefinition() : word.getSpelling();
    }

    private boolean grade(QuizPayload.Item item, String userAnswer) {
        if (userAnswer == null || userAnswer.isBlank()) {
            return false;
        }
        String answer = userAnswer.trim();
        if (QuizType.SPELLING.name().equals(item.getQuizType())) {
            // 拼写题：忽略大小写与首尾空格
            return answer.toLowerCase(Locale.ROOT)
                    .equals(item.getCorrectAnswer().trim().toLowerCase(Locale.ROOT));
        }
        // 选择题：比对所选选项的 wordId，不比文案
        try {
            return Long.valueOf(answer).equals(item.getCorrectWordId());
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
