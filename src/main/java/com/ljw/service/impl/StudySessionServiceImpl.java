package com.ljw.service.impl;

import com.ljw.algorithm.ReviewResult;
import com.ljw.algorithm.Sm2Algorithm;
import com.ljw.common.constant.AppConstants;
import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.enums.ProgressStatus;
import com.ljw.common.enums.SessionType;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.config.StudyProperties;
import com.ljw.dto.CreateSessionCommand;
import com.ljw.dto.SubmitAnswerCommand;
import com.ljw.entity.StudyPlan;
import com.ljw.entity.StudyRecord;
import com.ljw.entity.UserWordProgress;
import com.ljw.entity.Word;
import com.ljw.entity.WordBook;
import com.ljw.mapper.StudyPlanMapper;
import com.ljw.mapper.StudyRecordMapper;
import com.ljw.mapper.UserWordProgressMapper;
import com.ljw.mapper.WordBookItemMapper;
import com.ljw.mapper.WordBookMapper;
import com.ljw.mapper.WordMapper;
import com.ljw.service.CheckInService;
import com.ljw.service.LeaderboardService;
import com.ljw.service.NotebookService;
import com.ljw.service.ReviewScheduleService;
import com.ljw.service.StatisticsService;
import com.ljw.service.StudySessionService;
import com.ljw.util.JsonUtils;
import com.ljw.vo.AnswerResultVO;
import com.ljw.vo.SessionVO;
import com.ljw.vo.WordCardVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 学习会话实现。
 *
 * <p>取词两条路径：</p>
 * <ul>
 *   <li><b>新词</b>：{@code word_book_item LEFT JOIN user_word_progress ... IS NULL}，
 *       按 {@code sort_no} 顺序取未学过的；</li>
 *   <li><b>复习</b>：委托 {@link ReviewScheduleService#takeDue}——那边会先核对 Redis 队列
 *       与库里的到期数，不一致就重建，再按到期时间升序取词。</li>
 * </ul>
 *
 * <p>提交答案的顺序是刻意的：<b>DB 事务先提交，再写 Redis 队列</b>。
 * 用 {@link TransactionTemplate} 而不是 {@code @Transactional}，就是为了让"提交后"
 * 这件事在代码里是显式的、不会因为将来有人加注解而错位。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudySessionServiceImpl implements StudySessionService {

    // 会话 Hash 字段
    private static final String F_USER_ID = "userId";
    private static final String F_TYPE = "type";
    private static final String F_BOOK_ID = "bookId";
    private static final String F_WORD_IDS = "wordIds";
    private static final String F_CREATED_AT = "createdAt";
    private static final String F_DAILY_LIMIT = "dailyLimit";

    private final StudyPlanMapper studyPlanMapper;
    private final WordBookMapper wordBookMapper;
    private final WordBookItemMapper wordBookItemMapper;
    private final WordMapper wordMapper;
    private final UserWordProgressMapper progressMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final StringRedisTemplate redisTemplate;
    private final JsonUtils jsonUtils;
    private final TransactionTemplate transactionTemplate;
    private final StudyProperties studyProperties;
    private final ReviewScheduleService reviewScheduleService;
    private final NotebookService notebookService;
    private final CheckInService checkInService;
    private final LeaderboardService leaderboardService;
    private final StatisticsService statisticsService;

    @Override
    public SessionVO create(CreateSessionCommand command) {
        Long userId = UserContext.requireUserId();
        SessionType type = SessionType.of(command.getType());

        StudyPlan plan = studyPlanMapper.selectActiveByUser(userId);
        Long bookId = plan == null ? null : plan.getBookId();
        int dailyLimit;
        if (type == SessionType.RANDOM) {
            // 随机加练也要知道从哪本书里抽，没有计划就没有取词范围
            if (plan == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "尚未创建学习计划");
            }
            dailyLimit = studyProperties.getRandomLimitMax();
        } else if (plan != null) {
            dailyLimit = type == SessionType.NEW ? plan.getDailyNewLimit() : plan.getDailyReviewLimit();
        } else if (type == SessionType.REVIEW) {
            // 计划结束后历史词仍要复习：没有计划就没有"每日目标"，按系统上限放行。
            // 新词则必须有计划——没有计划就不知道从哪本书里取。
            dailyLimit = studyProperties.getReviewLimitMax();
        } else {
            throw new BusinessException(ResultCode.NOT_FOUND, "尚未创建学习计划");
        }

        int todayCount = studyRecordMapper.countByUserAndActionOnDate(userId, type.name(), LocalDate.now());
        int remaining = Math.max(dailyLimit - todayCount, 0);
        // 随机学习不传 limit 时按固定小批量抽：一次 200 张卡没人学得完
        int want = command.getLimit() == null
                ? (type == SessionType.RANDOM ? studyProperties.getRandomDefaultSize() : dailyLimit)
                : command.getLimit();
        int take = Math.min(want, remaining);

        List<Long> wordIds = switch (type) {
            case NEW -> take <= 0
                    ? List.of()
                    : wordBookItemMapper.selectUnlearnedWordIds(bookId, userId, take);
            case REVIEW -> take <= 0
                    ? List.of()
                    : reviewScheduleService.takeDue(userId, take);
            case RANDOM -> take <= 0
                    ? List.of()
                    : wordBookItemMapper.selectRandomWordIds(bookId, take);
        };

        SessionVO.SessionVOBuilder builder = SessionVO.builder()
                .type(type.name())
                .typeDesc(type.getDesc())
                .bookId(bookId)
                .bookName(bookId == null ? null : resolveBookName(bookId))
                .todayCount(todayCount)
                .dailyLimit(dailyLimit)
                .remaining(Math.max(remaining - wordIds.size(), 0));

        if (wordIds.isEmpty()) {
            // 额度用尽或该书已学完：200 + 空列表，不写会话，不报 404
            log.info("取词为空: userId={}, type={}, todayCount={}, dailyLimit={}",
                    userId, type, todayCount, dailyLimit);
            return builder.sessionId(null).cards(List.of()).build();
        }

        String sessionId = UUID.randomUUID().toString().replace("-", "");
        saveSession(sessionId, userId, type, bookId, wordIds, dailyLimit);
        builder.sessionId(sessionId)
                .cards(buildCards(userId, wordIds))
                .createdAt(LocalDateTime.now());

        log.info("创建学习会话: sessionId={}, userId={}, type={}, 词数={}",
                sessionId, userId, type, wordIds.size());
        return builder.build();
    }

    @Override
    public SessionVO get(String sessionId) {
        Long userId = UserContext.requireUserId();
        Map<Object, Object> hash = loadSession(sessionId);
        if (hash.isEmpty()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学习会话不存在或已过期");
        }
        requireOwner(hash, userId);

        SessionType type = SessionType.of(str(hash, F_TYPE));
        List<Long> wordIds = parseWordIds(str(hash, F_WORD_IDS));
        int dailyLimit = integer(hash, F_DAILY_LIMIT);
        int todayCount = studyRecordMapper.countByUserAndActionOnDate(userId, type.name(), LocalDate.now());
        // 无计划的复习会话没有词书，Hash 里存的是空串
        Long bookId = parseBookId(str(hash, F_BOOK_ID));

        return SessionVO.builder()
                .sessionId(sessionId)
                .type(type.name())
                .typeDesc(type.getDesc())
                .bookId(bookId)
                .bookName(bookId == null ? null : resolveBookName(bookId))
                .todayCount(todayCount)
                .dailyLimit(dailyLimit)
                // 与创建时口径一致：扣掉本会话已取走的卡，重连后数字不会变大
                .remaining(Math.max(dailyLimit - todayCount - wordIds.size(), 0))
                .cards(buildCards(userId, wordIds))
                .createdAt(LocalDateTime.parse(str(hash, F_CREATED_AT)))
                .build();
    }

    @Override
    public AnswerResultVO answer(String sessionId, SubmitAnswerCommand command) {
        Long userId = UserContext.requireUserId();
        Map<Object, Object> hash = loadSession(sessionId);
        if (hash.isEmpty()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学习会话不存在或已过期");
        }
        requireOwner(hash, userId);

        Long wordId = command.getWordId();
        // 词必须属于本次会话：否则用户可以拿任意词ID刷进度，等于绕过额度
        if (!parseWordIds(str(hash, F_WORD_IDS)).contains(wordId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该单词不属于本次会话");
        }

        SessionType type = SessionType.of(str(hash, F_TYPE));
        // 无计划的复习会话没有词书（Hash 里是空串），不能直接 Long.valueOf
        Long bookId = parseBookId(str(hash, F_BOOK_ID));
        int quality = command.getQuality();
        int durationMs = command.getDurationMs() == null ? 0 : command.getDurationMs();
        LocalDateTime now = LocalDateTime.now();

        ReviewResult result = transactionTemplate.execute(status -> {
            UserWordProgress current = progressMapper.selectByUserAndWord(userId, wordId);
            ReviewResult computed = Sm2Algorithm.calculate(current, quality, now);

            boolean passed = quality >= AppConstants.QUALITY_PASS;
            UserWordProgress entity = new UserWordProgress();
            entity.setUserId(userId);
            entity.setWordId(wordId);
            entity.setBookId(bookId == null ? AppConstants.NO_BOOK_ID : bookId);
            entity.setEaseFactor(computed.easeFactor());
            entity.setIntervalDays(computed.intervalDays());
            entity.setRepetitions(computed.repetitions());
            entity.setLapses((current == null ? 0 : current.getLapses()) + (passed ? 0 : 1));
            entity.setStatus(computed.status().name());
            entity.setNextReviewAt(computed.nextReviewAt());
            entity.setLastReviewAt(now);
            entity.setCorrectCount((current == null ? 0 : current.getCorrectCount()) + (passed ? 1 : 0));
            entity.setWrongCount((current == null ? 0 : current.getWrongCount()) + (passed ? 0 : 1));
            progressMapper.upsert(entity);

            StudyRecord record = new StudyRecord();
            record.setUserId(userId);
            record.setWordId(wordId);
            record.setSessionId(sessionId);
            record.setAction(type.name());
            record.setQuality(quality);
            record.setIsCorrect(passed);
            record.setDurationMs(durationMs);
            studyRecordMapper.insert(record);

            return computed;
        });

        // 事务已提交：再写复习队列。失败只告警——进度已落库，重试会造成重复流水
        long dueAt = result.nextReviewAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        try {
            redisTemplate.opsForZSet().add(RedisKeys.reviewDue(userId), String.valueOf(wordId), dueAt);
        } catch (Exception ex) {
            log.warn("复习队列写入失败，等待下次重建: userId={}, wordId={}, cause={}",
                    userId, wordId, ex.getMessage());
        }

        // 答错自动收录生词本（M6），同样在事务外。
        // 用同步而不是异步：这只是一条 INSERT IGNORE（<1ms），异步反而会让"刚答错的词
        // 立刻打开生词本却看不到"变成常见困惑；失败仍然只告警，不影响本次提交。
        if (quality < AppConstants.QUALITY_PASS) {
            try {
                notebookService.collectForgotten(userId, wordId);
            } catch (Exception ex) {
                log.warn("答错自动收录生词本失败，不影响本次提交: userId={}, wordId={}, cause={}",
                        userId, wordId, ex.getMessage());
            }
        }

        // 第 7 步：排行榜计分（周/月/总各 +1）。Redis 只是展示层，
        // 丢了能按流水重算，所以失败绝不能让用户看到"提交失败"
        leaderboardService.addScore(userId);

        // 第 8 步：自动打卡（当日首次学习）。内部按当日流水重算统计，重复调用结果一致，
        // 所以不需要"是不是首次"的判断——那条判断本身就会在并发下判错
        checkInService.autoCheckIn(userId);

        // 第 9 步：失效统计缓存，否则用户学完回统计页还会看到 5 分钟前的数字
        statisticsService.evictOverview(userId);

        int todayCount = studyRecordMapper.countByUserAndActionOnDate(userId, type.name(), LocalDate.now());
        log.info("提交答案: userId={}, wordId={}, q={}, reps={}, interval={}, status={}",
                userId, wordId, quality, result.repetitions(), result.intervalDays(), result.status());

        return AnswerResultVO.builder()
                .wordId(wordId)
                .quality(quality)
                .easeFactor(result.easeFactor())
                .repetitions(result.repetitions())
                .intervalDays(result.intervalDays())
                .nextReviewAt(result.nextReviewAt())
                .status(result.status().name())
                .statusDesc(result.status().getDesc())
                .mastered(result.mastered())
                .todayCount(todayCount)
                .dailyLimit(integer(hash, F_DAILY_LIMIT))
                .build();
    }

    // ---------------- 卡片 ----------------

    private List<WordCardVO> buildCards(Long userId, List<Long> wordIds) {
        if (wordIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Word> wordMap = new HashMap<>();
        for (Word word : wordMapper.selectByIds(wordIds)) {
            wordMap.put(word.getId(), word);
        }
        Map<Long, UserWordProgress> progressMap = new HashMap<>();
        for (UserWordProgress progress : progressMapper.selectByUserAndWordIds(userId, wordIds)) {
            progressMap.put(progress.getWordId(), progress);
        }

        List<WordCardVO> cards = new ArrayList<>(wordIds.size());
        for (Long wordId : wordIds) {
            Word word = wordMap.get(wordId);
            if (word == null) {
                continue;
            }
            UserWordProgress progress = progressMap.get(wordId);
            ProgressStatus status = progress == null
                    ? ProgressStatus.NEW : ProgressStatus.of(progress.getStatus());
            cards.add(WordCardVO.builder()
                    .id(word.getId())
                    .spelling(word.getSpelling())
                    .phoneticUk(word.getPhoneticUk())
                    .phoneticUs(word.getPhoneticUs())
                    .definition(word.getDefinition())
                    .exampleEn(word.getExampleEn())
                    .exampleCn(word.getExampleCn())
                    .status(status.name())
                    .statusDesc(status.getDesc())
                    .nextReviewAt(progress == null ? null : progress.getNextReviewAt())
                    .build());
        }
        return cards;
    }

    // ---------------- 会话存取 ----------------

    private void saveSession(String sessionId, Long userId, SessionType type,
                             Long bookId, List<Long> wordIds, int dailyLimit) {
        String key = RedisKeys.studySession(sessionId);
        Map<String, String> hash = new HashMap<>();
        hash.put(F_USER_ID, String.valueOf(userId));
        hash.put(F_TYPE, type.name());
        hash.put(F_BOOK_ID, bookId == null ? "" : String.valueOf(bookId));
        hash.put(F_WORD_IDS, jsonUtils.toJson(wordIds));
        hash.put(F_CREATED_AT, LocalDateTime.now().toString());
        hash.put(F_DAILY_LIMIT, String.valueOf(dailyLimit));
        redisTemplate.opsForHash().putAll(key, hash);
        redisTemplate.expire(key, Duration.ofHours(studyProperties.getSessionTtlHours()));
    }

    private Map<Object, Object> loadSession(String sessionId) {
        return redisTemplate.opsForHash().entries(RedisKeys.studySession(sessionId));
    }

    private void requireOwner(Map<Object, Object> hash, Long userId) {
        Long owner = Long.valueOf(str(hash, F_USER_ID));
        if (!owner.equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该会话");
        }
    }

    private List<Long> parseWordIds(String json) {
        Long[] ids = jsonUtils.fromJson(json, Long[].class);
        return ids == null ? List.of() : List.of(ids);
    }

    /** 无计划的复习会话没有词书，存的是空串；不能直接 Long.valueOf，那会抛数字格式异常 */
    private Long parseBookId(String raw) {
        return raw == null || raw.isBlank() ? null : Long.valueOf(raw);
    }

    private String resolveBookName(Long bookId) {
        WordBook book = wordBookMapper.selectById(bookId);
        return book == null ? "已删除词书" : book.getName();
    }

    private String str(Map<Object, Object> hash, String field) {
        Object value = hash.get(field);
        return value == null ? null : value.toString();
    }

    private int integer(Map<Object, Object> hash, String field) {
        String value = str(hash, field);
        return value == null ? 0 : Integer.parseInt(value);
    }
}
