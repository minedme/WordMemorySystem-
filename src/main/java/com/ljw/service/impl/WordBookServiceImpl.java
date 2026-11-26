package com.ljw.service.impl;

import com.github.pagehelper.PageHelper;
import com.ljw.common.constant.AppConstants;
import com.ljw.common.constant.RedisKeys;
import com.ljw.common.context.UserContext;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.common.result.PageResult;
import com.ljw.converter.WordBookConverter;
import com.ljw.dto.AddWordsCommand;
import com.ljw.dto.WordBookCreateCommand;
import com.ljw.dto.WordBookQuery;
import com.ljw.dto.WordBookUpdateCommand;
import com.ljw.entity.User;
import com.ljw.entity.WordBook;
import com.ljw.entity.WordBookItem;
import com.ljw.mapper.UserMapper;
import com.ljw.mapper.WordBookItemMapper;
import com.ljw.mapper.WordBookMapper;
import com.ljw.mapper.WordMapper;
import com.ljw.service.WordBookService;
import com.ljw.util.JsonUtils;
import com.ljw.util.PageUtils;
import com.ljw.vo.AddWordsResultVO;
import com.ljw.vo.WordBookVO;
import com.ljw.vo.WordVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 词书实现。
 *
 * <p>三条不可破坏的约束：</p>
 * <ol>
 *   <li><b>词数与关联同事务</b>：任何关联变更后立即 {@code COUNT} 回写
 *       {@code word_book.word_count}，不允许"稍后异步修正"——数字漂移最难排查；</li>
 *   <li><b>缓存只读降级</b>：Redis 故障时缓存读写全部吞掉异常走库，
 *       详情页不能因为缓存挂了而 500；</li>
 *   <li><b>私有词书不泄露存在性</b>：非管理员访问私有词书统一 404，
 *       而不是 403——403 等于告诉对方"这个 ID 存在"。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WordBookServiceImpl implements WordBookService {

    /** 词书详情缓存时长；关联变更会主动删除，这里只是兜底 */
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);
    /** 系统内置词书的创建人 ID */
    private static final long SYSTEM_CREATOR = 0L;

    private final WordBookMapper wordBookMapper;
    private final WordBookItemMapper wordBookItemMapper;
    private final WordMapper wordMapper;
    private final UserMapper userMapper;
    private final PageUtils pageUtils;
    private final StringRedisTemplate redisTemplate;
    private final JsonUtils jsonUtils;

    @Override
    public PageResult<WordBookVO> list(WordBookQuery query) {
        int page = pageUtils.resolvePage(query.getPage());
        int size = pageUtils.resolveSize(query.getSize());
        boolean publicOnly = !UserContext.isAdmin();

        PageHelper.startPage(page, size);
        List<WordBook> rows = wordBookMapper.selectList(
                trimToNull(query.getCategory()), trimToNull(query.getKeyword()), publicOnly);
        return pageUtils.of(page, size, rows, WordBookConverter::toVO);
    }

    @Override
    public WordBookVO detail(Long id) {
        WordBookVO cached = readCache(id);
        if (cached != null) {
            return cached;
        }

        WordBook book = requireVisibleBook(id);
        WordBookVO vo = WordBookConverter.toVO(book);
        vo.setCreatedByName(resolveCreatorName(book.getCreatedBy()));
        writeCache(vo);
        return vo;
    }

    @Override
    public PageResult<WordVO> words(Long bookId, Integer page, Integer size) {
        requireVisibleBook(bookId);
        int pageNo = pageUtils.resolvePage(page);
        int pageSize = pageUtils.resolveSize(size);

        PageHelper.startPage(pageNo, pageSize);
        List<WordVO> rows = wordMapper.selectPageByBook(bookId);
        return pageUtils.of(pageNo, pageSize, rows);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(WordBookCreateCommand command) {
        String name = command.getName().trim();
        if (wordBookMapper.selectByName(name) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "词书名称已存在");
        }

        WordBook book = new WordBook();
        book.setName(name);
        book.setCategory(command.getCategory());
        // 这两个列是 NOT NULL DEFAULT ''：显式写 null 会绕过默认值直接违反约束
        book.setDescription(trimToEmpty(command.getDescription()));
        book.setCover(trimToEmpty(command.getCover()));
        book.setWordCount(0);
        book.setIsPublic(command.getIsPublic() == null ? Boolean.TRUE : command.getIsPublic());
        book.setCreatedBy(UserContext.requireUserId());

        try {
            wordBookMapper.insert(book);
        } catch (DuplicateKeyException ex) {
            // 并发同名创建，uk_name 唯一索引兜底
            throw new BusinessException(ResultCode.CONFLICT, "词书名称已存在");
        }
        log.info("创建词书: bookId={}, name={}, operator={}", book.getId(), name, UserContext.getUserId());
        return book.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WordBookVO update(Long id, WordBookUpdateCommand command) {
        WordBook current = requireBookForUpdate(id);
        // 写前先删一次缓存：缩短"读请求读到旧值 → 我们删缓存 → 它把旧值写回"的窗口
        evictCache(id);
        String name = command.getName().trim();

        WordBook sameName = wordBookMapper.selectByName(name);
        if (sameName != null && !Objects.equals(sameName.getId(), id)) {
            throw new BusinessException(ResultCode.CONFLICT, "词书名称已存在");
        }

        current.setName(name);
        current.setCategory(command.getCategory());
        current.setDescription(trimToEmpty(command.getDescription()));
        current.setCover(trimToEmpty(command.getCover()));
        current.setIsPublic(command.getIsPublic() == null ? Boolean.TRUE : command.getIsPublic());
        wordBookMapper.update(current);

        evictCache(id);
        return WordBookConverter.toVO(wordBookMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireBookForUpdate(id);
        evictCache(id);
        wordBookMapper.deleteById(id);
        // 关联是纯关系数据，逻辑删除后会永久占着 uk_book_word，重建同名关联反而插不进去
        wordBookItemMapper.deleteByBookId(id);
        evictCache(id);
        log.info("删除词书: bookId={}, operator={}", id, UserContext.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AddWordsResultVO addWords(Long bookId, AddWordsCommand command) {
        // 先把词书行锁住：并发加词时后者会阻塞到前者提交，随后的"已关联集合"和 COUNT 才是准的
        requireBookForUpdate(bookId);
        evictCache(bookId);

        // 去重 + 保持前端传入顺序：重复点击"加入"不该产生重复关联，也不该报错
        List<Long> requested = new ArrayList<>(new LinkedHashSet<>(command.getWordIds()))
                .stream().filter(Objects::nonNull).toList();

        // 先过滤不存在的单词，避免插入悬空关联（本库按约定不建物理外键）
        Set<Long> existingWordIds = new HashSet<>();
        for (Long wordId : wordMapper.selectByIds(requested).stream().map(w -> w.getId()).toList()) {
            existingWordIds.add(wordId);
        }
        Set<Long> alreadyLinked = new HashSet<>(wordBookItemMapper.selectWordIdsByBook(bookId));

        int sortNo = wordBookItemMapper.selectMaxSortNo(bookId);
        List<WordBookItem> items = new ArrayList<>();
        for (Long wordId : requested) {
            if (!existingWordIds.contains(wordId) || !alreadyLinked.add(wordId)) {
                continue;
            }
            WordBookItem item = new WordBookItem();
            item.setBookId(bookId);
            item.setWordId(wordId);
            item.setSortNo(++sortNo);
            items.add(item);
        }

        for (int from = 0; from < items.size(); from += AppConstants.IMPORT_BATCH_SIZE) {
            int to = Math.min(from + AppConstants.IMPORT_BATCH_SIZE, items.size());
            wordBookItemMapper.batchInsert(items.subList(from, to));
        }

        int wordCount = recomputeWordCount(bookId);
        log.info("词书加词: bookId={}, 提交={}, 新增={}, 跳过={}",
                bookId, requested.size(), items.size(), requested.size() - items.size());

        return AddWordsResultVO.builder()
                .added(items.size())
                .skipped(requested.size() - items.size())
                .total(requested.size())
                .wordCount(wordCount)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int linkWords(Long bookId, List<Long> wordIds) {
        requireBookForUpdate(bookId);
        evictCache(bookId);

        Set<Long> alreadyLinked = new HashSet<>(wordBookItemMapper.selectWordIdsByBook(bookId));
        int sortNo = wordBookItemMapper.selectMaxSortNo(bookId);

        List<WordBookItem> items = new ArrayList<>();
        for (Long wordId : new LinkedHashSet<>(wordIds)) {
            if (wordId == null || !alreadyLinked.add(wordId)) {
                continue;
            }
            WordBookItem item = new WordBookItem();
            item.setBookId(bookId);
            item.setWordId(wordId);
            item.setSortNo(++sortNo);
            items.add(item);
        }

        for (int from = 0; from < items.size(); from += AppConstants.IMPORT_BATCH_SIZE) {
            int to = Math.min(from + AppConstants.IMPORT_BATCH_SIZE, items.size());
            wordBookItemMapper.batchInsert(items.subList(from, to));
        }
        recomputeWordCount(bookId);
        return items.size();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeWord(Long bookId, Long wordId) {
        requireBookForUpdate(bookId);
        evictCache(bookId);
        // DELETE 语义幂等：本来就没关联也返回成功，前端不必区分"删过了"和"删成功"
        wordBookItemMapper.deleteByBookAndWord(bookId, wordId);
        refreshWordCount(bookId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshWordCount(Long bookId) {
        wordBookMapper.updateWordCount(bookId);
        evictCache(bookId);
    }

    /** 重算并回写，返回最新总数（供 addWords 组装响应） */
    private int recomputeWordCount(Long bookId) {
        wordBookMapper.updateWordCount(bookId);
        int count = wordBookItemMapper.countByBook(bookId);
        evictCache(bookId);
        return count;
    }

    /** 存在性校验（管理员视角，不判断是否公开） */
    private WordBook requireBook(Long id) {
        WordBook book = wordBookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "词书不存在");
        }
        return book;
    }

    /**
     * 写路径的存在性校验：必须用加锁读。
     *
     * <p>不加锁的话，两个并发事务各自基于旧快照算出 {@code word_count}，
     * 后提交的会把前一个的结果覆盖成更小的值——数字对不上，而且很难复现。</p>
     */
    private WordBook requireBookForUpdate(Long id) {
        WordBook book = wordBookMapper.lockById(id);
        if (book == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "词书不存在");
        }
        return book;
    }

    /** 可见性校验：不存在与无权查看一律 404 */
    private WordBook requireVisibleBook(Long id) {
        WordBook book = wordBookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "词书不存在");
        }
        if (!Boolean.TRUE.equals(book.getIsPublic()) && !UserContext.isAdmin()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "词书不存在");
        }
        return book;
    }

    private String resolveCreatorName(Long createdBy) {
        if (createdBy == null || createdBy == SYSTEM_CREATOR) {
            return "系统";
        }
        User creator = userMapper.selectById(createdBy);
        return creator == null ? "已注销用户" : creator.getNickname();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** NOT NULL DEFAULT '' 的列必须传空串：显式 null 会绕过默认值并触发约束错误 */
    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    // ---------------- 缓存：读写失败一律降级 ----------------

    private WordBookVO readCache(Long id) {
        try {
            String json = redisTemplate.opsForValue().get(RedisKeys.cacheWordBook(id));
            return json == null ? null : jsonUtils.fromJson(json, WordBookVO.class);
        } catch (Exception ex) {
            log.warn("词书缓存读取失败，回落数据库: bookId={}, cause={}", id, ex.getMessage());
            return null;
        }
    }

    private void writeCache(WordBookVO vo) {
        try {
            redisTemplate.opsForValue()
                    .set(RedisKeys.cacheWordBook(vo.getId()), jsonUtils.toJson(vo), CACHE_TTL);
        } catch (Exception ex) {
            log.warn("词书缓存写入失败，已忽略: bookId={}, cause={}", vo.getId(), ex.getMessage());
        }
    }

    private void evictCache(Long id) {
        try {
            redisTemplate.delete(RedisKeys.cacheWordBook(id));
        } catch (Exception ex) {
            log.warn("词书缓存清理失败，已忽略: bookId={}, cause={}", id, ex.getMessage());
        }
    }
}
