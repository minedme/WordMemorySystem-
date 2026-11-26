package com.ljw.service.impl;

import com.ljw.common.constant.AppConstants;
import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.enums.ImportStatus;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.config.ImportProperties;
import com.ljw.entity.Word;
import com.ljw.mapper.WordBookMapper;
import com.ljw.mapper.WordMapper;
import com.ljw.service.WordBookService;
import com.ljw.service.WordImportService;
import com.ljw.util.JsonUtils;
import com.ljw.vo.ImportProgressVO;
import com.ljw.vo.ImportTaskVO;
import com.opencsv.CSVReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 词库导入实现。
 *
 * <p>处理链路：<b>同步校验</b>（类型/大小/编码/词书存在/幂等键）→ 落 Redis 进度 →
 * 丢线程池 → <b>异步解析</b> → 按批 UPSERT（每批 500）→ 关联词书 → 回写词数。</p>
 *
 * <p>几个刻意的取舍：</p>
 * <ol>
 *   <li><b>编码校验放在同步阶段</b>：非 UTF-8 文件当场 415，不让用户等 30 秒才看到失败；</li>
 *   <li><b>每批独立提交</b>：导入不在一个大事务里，中途失败已入库的批次保留，
 *       配合 {@code PARTIAL} 状态 + 幂等键，重传同一文件不会产生重复数据；</li>
 *   <li><b>新增/更新分开计数</b>：每批先按 spelling 查一次已存在集合，
 *       再执行 UPSERT——MySQL 的 affected rows 是 1/2 混合值，靠它算不准；</li>
 *   <li><b>进度写 Redis 而非数据库</b>：单实例部署够用，且天然 24 小时过期，
 *       不用为临时任务建表。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WordImportServiceImpl implements WordImportService {

    /** CSV 允许的扩展名 */
    private static final String EXT_CSV = "csv";
    /** JSON 允许的扩展名 */
    private static final String EXT_JSON = "json";
    /** 单文件最多解析行数，防 20MB 全短行文件把堆吃满 */
    private static final int MAX_ROWS = 200_000;
    /** 释义最大保存长度，超长截断（列类型是 TEXT，但没必要存进无意义的长文本） */
    private static final int MAX_DEFINITION_LENGTH = 2000;
    /** 拼写最大长度，与表结构 varchar(64) 对齐 */
    private static final int MAX_SPELLING_LENGTH = 64;

    // 进度 Hash 的字段名，读写必须一致
    private static final String F_STATUS = "status";
    private static final String F_FILE_NAME = "fileName";
    private static final String F_BOOK_ID = "bookId";
    private static final String F_TOTAL = "total";
    private static final String F_PROCESSED = "processed";
    private static final String F_INSERTED = "inserted";
    private static final String F_UPDATED = "updated";
    private static final String F_FAILED = "failed";
    private static final String F_MESSAGES = "messages";
    private static final String F_CREATED_AT = "createdAt";
    private static final String F_FINISHED_AT = "finishedAt";

    // 表头别名：兼容 snake_case（本工程样例文件）与 camelCase（前端导出）
    private static final List<String> ALIAS_SPELLING = List.of("spelling", "word", "单词");
    private static final List<String> ALIAS_PHONETIC_UK = List.of("phoneticuk", "phonetic", "uk", "英式音标");
    private static final List<String> ALIAS_PHONETIC_US = List.of("phoneticus", "us", "美式音标");
    private static final List<String> ALIAS_DEFINITION = List.of("definition", "translation", "meaning", "释义", "中文释义");
    private static final List<String> ALIAS_EXAMPLE_EN = List.of("exampleen", "sentence", "example", "例句");
    private static final List<String> ALIAS_EXAMPLE_CN = List.of("examplecn", "sentencecn", "translation_of_sentence", "例句翻译");

    private final WordMapper wordMapper;
    private final WordBookMapper wordBookMapper;
    private final WordBookService wordBookService;
    private final StringRedisTemplate redisTemplate;
    private final JsonUtils jsonUtils;
    private final ImportProperties importProperties;

    @Qualifier("importExecutor")
    private final ThreadPoolExecutor importExecutor;

    @Override
    public ImportTaskVO submit(MultipartFile file, Long bookId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "请选择要导入的文件");
        }

        String fileName = file.getOriginalFilename() == null ? "未命名" : file.getOriginalFilename();
        String extension = extensionOf(fileName);
        if (!EXT_CSV.equals(extension) && !EXT_JSON.equals(extension)) {
            throw new BusinessException(ResultCode.UNSUPPORTED_MEDIA, "仅支持 .csv 或 .json 文件");
        }

        long maxBytes = (long) importProperties.getMaxFileMb() * 1024 * 1024;
        if (file.getSize() > maxBytes) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "文件不能超过 " + importProperties.getMaxFileMb() + "MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "文件读取失败，请重新上传");
        }
        // 编码错误必须在同步阶段暴露：异步任务里报错，用户只能看到一个语焉不详的 FAILED
        String content = decodeUtf8(bytes);

        if (bookId != null && wordBookMapper.selectById(bookId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "目标词书不存在");
        }

        Long operatorId = UserContext.requireUserId();
        String md5 = DigestUtils.md5DigestAsHex(bytes);
        // 幂等维度 = 文件 + 操作人 + 目标词书：同一份词表导入不同词书是两件事
        String idempotentKey = RedisKeys.importIdempotent(md5, operatorId, bookId);
        Duration ttl = Duration.ofHours(importProperties.getProgressTtlHours());

        // SETNX 抢锁，而不是"先 get 再 set"：后者在双击/并发提交时两边都查不到键，
        // 会各自建一个任务、把同一个文件跑两遍（数据不会错，但白跑一倍且返回两个 taskId）
        for (int attempt = 0; attempt < 2; attempt++) {
            String taskId = UUID.randomUUID().toString().replace("-", "");
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(idempotentKey, taskId, ttl);
            if (Boolean.TRUE.equals(acquired)) {
                initProgress(taskId, fileName, bookId, operatorId, ttl);
                // 提交即返回：解析、入库全部在线程池里做
                importExecutor.execute(() -> runImport(taskId, fileName, bookId, extension, content));
                log.info("导入任务已受理: taskId={}, file={}, bookId={}, operator={}",
                        taskId, fileName, bookId, operatorId);
                return ImportTaskVO.builder()
                        .taskId(taskId)
                        .status(ImportStatus.QUEUED.name())
                        .statusDesc(ImportStatus.QUEUED.getDesc())
                        .reused(false)
                        .build();
            }

            String runningTaskId = redisTemplate.opsForValue().get(idempotentKey);
            if (runningTaskId == null) {
                // 键刚好过期，重试一次抢锁
                continue;
            }
            ImportProgressVO existing = progress(runningTaskId);
            if (existing != null) {
                log.info("导入命中等幂键，返回原任务: taskId={}, file={}", runningTaskId, fileName);
                return ImportTaskVO.builder()
                        .taskId(runningTaskId)
                        .status(existing.getStatus())
                        .statusDesc(existing.getStatusDesc())
                        .reused(true)
                        .build();
            }
            // 键在但进度没了（并发请求刚抢到锁、还没写进度，或进度先过期）：
            // 清掉陈旧键再抢一次；仍是别人抢到就按"排队中"返回同一个 taskId
            redisTemplate.delete(idempotentKey);
            String followUp = redisTemplate.opsForValue().get(idempotentKey);
            if (followUp != null) {
                return ImportTaskVO.builder()
                        .taskId(followUp)
                        .status(ImportStatus.QUEUED.name())
                        .statusDesc(ImportStatus.QUEUED.getDesc())
                        .reused(true)
                        .build();
            }
        }

        throw new BusinessException(ResultCode.SERVICE_UNAVAILABLE, "导入任务提交冲突，请稍后重试");
    }

    @Override
    public ImportProgressVO progress(String taskId) {
        Map<Object, Object> hash = redisTemplate.opsForHash().entries(RedisKeys.importProgress(taskId));
        if (hash.isEmpty()) {
            return null;
        }
        ImportStatus status = ImportStatus.of(str(hash, F_STATUS, ImportStatus.QUEUED.name()));
        String bookIdText = str(hash, F_BOOK_ID, null);
        return ImportProgressVO.builder()
                .taskId(taskId)
                .status(status.name())
                .statusDesc(status.getDesc())
                .fileName(str(hash, F_FILE_NAME, null))
                .bookId(bookIdText == null ? null : Long.valueOf(bookIdText))
                .total(integer(hash, F_TOTAL))
                .processed(integer(hash, F_PROCESSED))
                .inserted(integer(hash, F_INSERTED))
                .updated(integer(hash, F_UPDATED))
                .failed(integer(hash, F_FAILED))
                .messages(splitMessages(str(hash, F_MESSAGES, null)))
                .createdAt(time(hash, F_CREATED_AT))
                .finishedAt(time(hash, F_FINISHED_AT))
                .build();
    }

    // ---------------- 异步执行 ----------------

    private void runImport(String taskId, String fileName, Long bookId, String extension, String content) {
        long start = System.currentTimeMillis();
        try {
            updateStatus(taskId, ImportStatus.RUNNING);

            ParsedResult parsed = parse(content, extension);
            int total = parsed.words().size() + parsed.errors().size();

            Counter counter = new Counter();
            counter.failed = parsed.errors().size();
            writeCounters(taskId, total, counter, parsed.errors(), null);

            List<Word> words = parsed.words();
            int batchSize = importProperties.getBatchSize();
            for (int from = 0; from < words.size(); from += batchSize) {
                int to = Math.min(from + batchSize, words.size());
                List<Word> batch = words.subList(from, to);

                List<String> spellings = batch.stream().map(Word::getSpelling).toList();
                int existed = wordMapper.selectBySpellings(spellings).size();
                wordMapper.batchUpsert(batch);

                counter.inserted += batch.size() - existed;
                counter.updated += existed;
                counter.processed += batch.size();
                writeCounters(taskId, total, counter, parsed.errors(), null);
            }

            if (bookId != null) {
                linkToBook(bookId, words);
            }

            ImportStatus finalStatus = resolveStatus(counter);
            writeCounters(taskId, total, counter, parsed.errors(), finalStatus);
            log.info("导入完成: taskId={}, file={}, total={}, 新增={}, 更新={}, 失败={}, 耗时={}ms",
                    taskId, fileName, total, counter.inserted, counter.updated, counter.failed,
                    System.currentTimeMillis() - start);
        } catch (Exception ex) {
            log.error("导入失败: taskId={}, file={}", taskId, fileName, ex);
            markFailed(taskId, ex);
        }
    }

    /** 结果状态：全成功 / 部分成功 / 全失败 */
    private ImportStatus resolveStatus(Counter counter) {
        if (counter.failed == 0) {
            return ImportStatus.SUCCESS;
        }
        return counter.processed > 0 ? ImportStatus.PARTIAL : ImportStatus.FAILED;
    }

    /**
     * 把本次导入的词并入目标词书。
     *
     * <p>按批调用 {@code WordBookService#linkWords}：每批自带行锁与事务，
     * 多个导入并发时排序号仍然连续，不会出现"两批词共用同一个 sort_no"。
     * 已关联的词由对方跳过，这里不做重复判断。</p>
     */
    private void linkToBook(Long bookId, List<Word> words) {
        // 先把本次所有词 ID 收齐，再一次性并入：分多次调用会让并发导入的批次交错，
        // 词书内出现 Aimport[1..500]、Bimport[1..500]、Aimport[501..1000] 这种乱序
        List<Long> wordIds = new ArrayList<>(words.size());
        int chunk = AppConstants.IMPORT_BATCH_SIZE;
        for (int from = 0; from < words.size(); from += chunk) {
            int to = Math.min(from + chunk, words.size());
            List<String> spellings = words.subList(from, to).stream().map(Word::getSpelling).toList();
            wordIds.addAll(wordMapper.selectBySpellings(spellings).stream().map(Word::getId).toList());
        }
        int added = wordBookService.linkWords(bookId, wordIds);
        log.info("导入并入词书: bookId={}, 新增关联={}", bookId, added);
    }

    // ---------------- 解析 ----------------

    private ParsedResult parse(String content, String extension) {
        return EXT_JSON.equals(extension) ? parseJson(content) : parseCsv(content);
    }

    private ParsedResult parseCsv(String content) {
        List<Word> words = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        try (CSVReader reader = new CSVReader(new StringReader(content))) {
            String[] header = reader.readNext();
            if (header == null) {
                throw new BusinessException(ResultCode.PARAM_INVALID, "文件内容为空");
            }
            Map<String, Integer> index = indexOfHeader(header);
            if (!hasAny(index, ALIAS_SPELLING)) {
                throw new BusinessException(ResultCode.PARAM_INVALID,
                        "CSV 缺少表头 spelling（可用 spelling,phonetic_uk,phonetic_us,definition,example_en,example_cn）");
            }

            int lineNo = 1;
            String[] cells;
            while ((cells = reader.readNext()) != null) {
                lineNo++;
                if (lineNo > MAX_ROWS) {
                    throw new BusinessException(ResultCode.PARAM_INVALID,
                            "单次最多导入 " + MAX_ROWS + " 行，请拆分文件");
                }
                collect(words, errors, seen, lineNo,
                        cell(cells, index, ALIAS_SPELLING),
                        cell(cells, index, ALIAS_PHONETIC_UK),
                        cell(cells, index, ALIAS_PHONETIC_US),
                        cell(cells, index, ALIAS_DEFINITION),
                        cell(cells, index, ALIAS_EXAMPLE_EN),
                        cell(cells, index, ALIAS_EXAMPLE_CN));
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "CSV 解析失败：" + safeMessage(ex));
        }
        return new ParsedResult(words, errors);
    }

    private ParsedResult parseJson(String content) {
        List<Word> words = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        JsonNode root;
        try {
            root = jsonUtils.readTree(content);
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "JSON 解析失败，请检查文件格式");
        }
        if (root == null || !root.isArray()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "JSON 顶层必须是数组");
        }

        int index = 0;
        for (JsonNode node : root) {
            index++;
            if (index > MAX_ROWS) {
                throw new BusinessException(ResultCode.PARAM_INVALID,
                        "单次最多导入 " + MAX_ROWS + " 行，请拆分文件");
            }
            collect(words, errors, seen, index,
                    jsonField(node, ALIAS_SPELLING),
                    jsonField(node, ALIAS_PHONETIC_UK),
                    jsonField(node, ALIAS_PHONETIC_US),
                    jsonField(node, ALIAS_DEFINITION),
                    jsonField(node, ALIAS_EXAMPLE_EN),
                    jsonField(node, ALIAS_EXAMPLE_CN));
        }
        return new ParsedResult(words, errors);
    }

    /** 单行入库：先校验，坏行只记摘要不打断整体流程 */
    private void collect(List<Word> words, List<String> errors, Set<String> seen, int rowNo,
                         String spelling, String uk, String us, String definition,
                         String exampleEn, String exampleCn) {
        String word = spelling == null ? "" : spelling.trim();
        if (word.isEmpty()) {
            addError(errors, rowNo, "拼写为空");
            return;
        }
        if (word.length() > MAX_SPELLING_LENGTH) {
            addError(errors, rowNo, "拼写超过 " + MAX_SPELLING_LENGTH + " 个字符");
            return;
        }
        String meaning = definition == null ? "" : definition.trim();
        if (meaning.isEmpty()) {
            addError(errors, rowNo, "释义为空");
            return;
        }
        // 文件内重复行直接折叠：同一批里出现两次会浪费一次 UPSERT，还会把"更新"算两次
        if (!seen.add(word.toLowerCase(Locale.ROOT))) {
            return;
        }

        Word entity = new Word();
        entity.setSpelling(word);
        // 音标与例句列是 NOT NULL DEFAULT ''：传 null 会绕过默认值直接报约束错误
        entity.setPhoneticUk(trimToEmpty(uk));
        entity.setPhoneticUs(trimToEmpty(us));
        entity.setDefinition(meaning.length() > MAX_DEFINITION_LENGTH
                ? meaning.substring(0, MAX_DEFINITION_LENGTH) : meaning);
        entity.setExampleEn(trimToEmpty(exampleEn));
        entity.setExampleCn(trimToEmpty(exampleCn));
        words.add(entity);
    }

    private void addError(List<String> errors, int rowNo, String reason) {
        // 只保留前 N 条：万行全错时全量返回没有意义，还会把 Redis 和响应体撑大
        if (errors.size() < AppConstants.IMPORT_FAIL_DETAIL_LIMIT) {
            errors.add("第 " + rowNo + " 行：" + reason);
        }
    }

    // ---------------- 进度读写 ----------------

    private void initProgress(String taskId, String fileName, Long bookId, Long operatorId, Duration ttl) {
        String key = RedisKeys.importProgress(taskId);
        Map<String, String> hash = new HashMap<>();
        hash.put(F_STATUS, ImportStatus.QUEUED.name());
        hash.put(F_FILE_NAME, fileName);
        hash.put(F_BOOK_ID, bookId == null ? "" : String.valueOf(bookId));
        hash.put(F_TOTAL, "0");
        hash.put(F_PROCESSED, "0");
        hash.put(F_INSERTED, "0");
        hash.put(F_UPDATED, "0");
        hash.put(F_FAILED, "0");
        hash.put(F_MESSAGES, "");
        hash.put(F_CREATED_AT, LocalDateTime.now().toString());
        redisTemplate.opsForHash().putAll(key, hash);
        redisTemplate.expire(key, ttl);
        log.debug("初始化导入进度: taskId={}, operator={}", taskId, operatorId);
    }

    private void updateStatus(String taskId, ImportStatus status) {
        redisTemplate.opsForHash().put(RedisKeys.importProgress(taskId), F_STATUS, status.name());
    }

    private void writeCounters(String taskId, int total, Counter counter,
                               List<String> errors, ImportStatus finalStatus) {
        Map<String, String> hash = new HashMap<>();
        hash.put(F_TOTAL, String.valueOf(total));
        hash.put(F_PROCESSED, String.valueOf(counter.processed));
        hash.put(F_INSERTED, String.valueOf(counter.inserted));
        hash.put(F_UPDATED, String.valueOf(counter.updated));
        hash.put(F_FAILED, String.valueOf(counter.failed));
        hash.put(F_MESSAGES, String.join("\n", errors));
        if (finalStatus != null) {
            hash.put(F_STATUS, finalStatus.name());
            hash.put(F_FINISHED_AT, LocalDateTime.now().toString());
        }
        redisTemplate.opsForHash().putAll(RedisKeys.importProgress(taskId), hash);
    }

    private void markFailed(String taskId, Exception ex) {
        try {
            Map<String, String> hash = new HashMap<>();
            hash.put(F_STATUS, ImportStatus.FAILED.name());
            hash.put(F_MESSAGES, "导入中断：" + safeMessage(ex));
            hash.put(F_FINISHED_AT, LocalDateTime.now().toString());
            redisTemplate.opsForHash().putAll(RedisKeys.importProgress(taskId), hash);
        } catch (Exception redisEx) {
            log.error("导入失败且进度回写失败: taskId={}", taskId, redisEx);
        }
    }

    // ---------------- 小工具 ----------------

    private String decodeUtf8(byte[] bytes) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
            // 兼容 Excel 导出的 BOM，否则第一列表头会变成 "\uFEFFspelling" 而匹配不到
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (CharacterCodingException ex) {
            throw new BusinessException(ResultCode.UNSUPPORTED_MEDIA,
                    "文件必须为 UTF-8 编码，请另存为 UTF-8 后重试");
        }
    }

    /** 表头归一化：小写 + 去掉下划线与空格，使 phonetic_uk / phoneticUk 都能命中 */
    private Map<String, Integer> indexOfHeader(String[] header) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            String key = normalize(header[i]);
            if (key != null) {
                index.putIfAbsent(key, i);
            }
        }
        return index;
    }

    private boolean hasAny(Map<String, Integer> index, List<String> aliases) {
        return aliases.stream().anyMatch(alias -> index.containsKey(normalize(alias)));
    }

    private String cell(String[] cells, Map<String, Integer> index, List<String> aliases) {
        for (String alias : aliases) {
            Integer position = index.get(normalize(alias));
            if (position != null && position < cells.length) {
                return cells[position];
            }
        }
        return null;
    }

    private String jsonField(JsonNode node, List<String> aliases) {
        for (String alias : aliases) {
            JsonNode value = node.get(alias);
            if (value != null && !value.isNull()) {
                return value.asString();
            }
        }
        return null;
    }

    private String normalize(String name) {
        if (name == null) {
            return null;
        }
        String key = name.replace("\uFEFF", "").replace("_", "").replace("-", "")
                .replace(" ", "").trim().toLowerCase(Locale.ROOT);
        return key.isEmpty() ? null : key;
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** NOT NULL DEFAULT '' 的列必须传空串 */
    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String safeMessage(Throwable ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return ex.getClass().getSimpleName();
        }
        // 只回可读信息，不把堆栈或 SQL 抛给前端
        return message.length() > 200 ? message.substring(0, 200) : message;
    }

    private String str(Map<Object, Object> hash, String field, String defaultValue) {
        Object value = hash.get(field);
        if (value == null) {
            return defaultValue;
        }
        String text = value.toString();
        return text.isEmpty() ? defaultValue : text;
    }

    private int integer(Map<Object, Object> hash, String field) {
        String value = str(hash, field, "0");
        return value == null ? 0 : Integer.parseInt(value);
    }

    private LocalDateTime time(Map<Object, Object> hash, String field) {
        String value = str(hash, field, null);
        return value == null ? null : LocalDateTime.parse(value);
    }

    private List<String> splitMessages(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split("\n")).filter(line -> !line.isBlank()).toList();
    }

    /** 解析结果：可入库的词 + 坏行摘要 */
    private record ParsedResult(List<Word> words, List<String> errors) {
    }

    /** 导入计数器，避免方法签名里堆五个 int */
    private static final class Counter {
        private int processed;
        private int inserted;
        private int updated;
        private int failed;
    }
}
