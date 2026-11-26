-- =============================================================================
-- 单词记忆与间隔复习系统 —— 建库建表脚本
-- 对应文档：《单词记忆与间隔复习系统 开发设计文档》v2.0 第 7 章
-- 目标版本：MySQL 8.0（字符集 utf8mb4 / 排序规则 utf8mb4_0900_ai_ci）
--
-- 执行方式（Windows 控制台为 GBK，必须显式指定字符集，否则中文注释乱码）：
--   mysql -uroot -p --default-character-set=utf8mb4 < sql/01_schema.sql
--
-- 说明：
--   1. 全部使用 IF NOT EXISTS，可重复执行，不会删数据。
--   2. 不使用物理外键与级联，关联完整性由应用层保证（阿里巴巴手册强制项）。
--   3. 每张表 / 每个字段必须有注释。
--   4. 主数据表（sys_user / word_book / word）使用 is_deleted 逻辑删除，从表不做逻辑删除。
-- =============================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `word_memory`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `word_memory`;

-- =============================================================================
-- 1. sys_user 用户表
--    令牌版本 token_version 是"禁用用户 / 改密后全部 JWT 立即失效"的落地点：
--    过滤器比对 JWT 载荷中的 ver 与用户当前 token_version，不一致即 401。
--    AUTO_INCREMENT 起点 1001，使首个用户 id 为 1001（与文档中的 Redis Key 示例一致）。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `sys_user`
(
    `id`            BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`      VARCHAR(50)      NOT NULL COMMENT '登录名：4-20 位字母/数字/下划线',
    `password`      VARCHAR(100)     NOT NULL COMMENT 'BCrypt 密文（固定 60 字符，预留升级空间）',
    `nickname`      VARCHAR(50)      NOT NULL DEFAULT '' COMMENT '昵称，为空时前端回落显示 username',
    `avatar`        VARCHAR(255)     NOT NULL DEFAULT '/avatar/default.png' COMMENT '头像地址',
    `role`          VARCHAR(20)      NOT NULL DEFAULT 'USER' COMMENT '角色：USER 普通用户 / ADMIN 管理员',
    `status`        TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 禁用',
    `token_version` INT UNSIGNED     NOT NULL DEFAULT 1 COMMENT '令牌版本号：禁用或改密时 +1，使该用户全部历史令牌失效',
    `is_deleted`    TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 / 1 已删除',
    `gmt_create`    DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`  DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  AUTO_INCREMENT = 1001 COMMENT ='用户表';

-- =============================================================================
-- 2. word_book 词书表
--    word_count 为冗余字段：任何关联变更必须在同一事务内重算，并删除词书缓存。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `word_book`
(
    `id`           BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`         VARCHAR(100)     NOT NULL COMMENT '词书名称，全局唯一',
    `category`     VARCHAR(30)      NOT NULL COMMENT '分类：CET4/CET6/KY/IELTS/TOEFL/GRE',
    `description`  VARCHAR(500)     NOT NULL DEFAULT '' COMMENT '简介（纯文本，前端转义展示）',
    `cover`        VARCHAR(255)     NOT NULL DEFAULT '' COMMENT '封面地址',
    `word_count`   INT              NOT NULL DEFAULT 0 COMMENT '冗余单词数，与 word_book_item 同事务维护',
    `is_public`    TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '是否公开：1 公开 / 0 私有',
    `is_deleted`   TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 / 1 已删除',
    `created_by`   BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '创建人 ID，0 表示系统内置',
    `gmt_create`   DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`),
    KEY `idx_category` (`category`, `is_deleted`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='词书表';

-- =============================================================================
-- 3. word 单词表
--    spelling 全局唯一，是导入去重（UPSERT）的键。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `word`
(
    `id`           BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `spelling`     VARCHAR(100)     NOT NULL COMMENT '拼写，全局唯一，导入去重键',
    `phonetic_uk`  VARCHAR(100)     NOT NULL DEFAULT '' COMMENT '英式音标',
    `phonetic_us`  VARCHAR(100)     NOT NULL DEFAULT '' COMMENT '美式音标',
    `definition`   TEXT             NOT NULL COMMENT '中文释义，多个义项用中文分号分隔',
    `example_en`   VARCHAR(500)     NOT NULL DEFAULT '' COMMENT '英文例句',
    `example_cn`   VARCHAR(500)     NOT NULL DEFAULT '' COMMENT '例句翻译',
    `is_deleted`   TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 / 1 已删除',
    `gmt_create`   DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_spelling` (`spelling`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='单词表';

-- =============================================================================
-- 4. word_tag 单词标签表
-- =============================================================================
CREATE TABLE IF NOT EXISTS `word_tag`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `word_id`    BIGINT UNSIGNED NOT NULL COMMENT '单词 ID',
    `tag`        VARCHAR(50)     NOT NULL COMMENT '标签：cet4 / cet6 / 考研 / 高频 等',
    `gmt_create` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_word_tag` (`word_id`, `tag`),
    KEY `idx_tag` (`tag`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='单词标签表';

-- =============================================================================
-- 5. word_book_item 词书单词关联表
--    uk_book_word 同时承担"去重"与"并发防重插"职责；sort_no 决定取词顺序。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `word_book_item`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `book_id`    BIGINT UNSIGNED NOT NULL COMMENT '词书 ID',
    `word_id`    BIGINT UNSIGNED NOT NULL COMMENT '单词 ID',
    `sort_no`    INT             NOT NULL DEFAULT 0 COMMENT '词书内排序号，越小越靠前；追加时取当前最大值 +1',
    `gmt_create` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_book_word` (`book_id`, `word_id`),
    KEY `idx_book_sort` (`book_id`, `sort_no`),
    KEY `idx_word` (`word_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='词书单词关联表';

-- =============================================================================
-- 6. user_study_plan 学习计划表
--    同一用户同时只允许 1 个 ACTIVE 计划；该约束由 Service 在事务内保证，
--    数据库不建唯一索引（需兼容多条 FINISHED 历史记录）。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `user_study_plan`
(
    `id`                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`            BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    `book_id`            BIGINT UNSIGNED NOT NULL COMMENT '词书 ID',
    `daily_new_limit`    INT             NOT NULL DEFAULT 20 COMMENT '每日新词上限（5-100）',
    `daily_review_limit` INT             NOT NULL DEFAULT 100 COMMENT '每日复习上限（10-500）',
    `status`             VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE 进行中 / FINISHED 已结束',
    `start_date`         DATE            NOT NULL COMMENT '开始日期',
    `gmt_create`         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_status` (`user_id`, `status`),
    KEY `idx_book` (`book_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='学习计划表';

-- =============================================================================
-- 7. user_word_progress 用户单词进度表（SM-2 核心，系统唯一强一致的业务表）
--    写路径必须使用 (user_id, word_id) 的原子 UPSERT，禁止"先查后插"。
--    idx_user_next 同时覆盖 WHERE(next_review_at) 与 ORDER BY，是复习取词的关键索引。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `user_word_progress`
(
    `id`             BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`        BIGINT UNSIGNED  NOT NULL COMMENT '用户 ID',
    `word_id`        BIGINT UNSIGNED  NOT NULL COMMENT '单词 ID',
    `book_id`        BIGINT UNSIGNED  NOT NULL COMMENT '所属词书 ID（进度按用户+单词唯一，与词书无关）',
    `ease_factor`    DECIMAL(4, 2)    NOT NULL DEFAULT 2.50 COMMENT '难度因子 EF，下限 1.30，上限 5.00',
    `interval_days`  INT              NOT NULL DEFAULT 0 COMMENT '当前复习间隔（天）',
    `repetitions`    INT              NOT NULL DEFAULT 0 COMMENT '连续答对次数，答错归零',
    `lapses`         INT              NOT NULL DEFAULT 0 COMMENT '遗忘次数（quality < 3 的累计）',
    `status`         VARCHAR(20)      NOT NULL DEFAULT 'NEW' COMMENT '状态：NEW/LEARNING/REVIEW/MASTERED',
    `next_review_at` DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下次复习时间，复习队列 ZSet 的 score 来源',
    `last_review_at` DATETIME         NULL     DEFAULT NULL COMMENT '最近一次复习时间，从未复习为 NULL',
    `correct_count`  INT              NOT NULL DEFAULT 0 COMMENT '累计答对次数',
    `wrong_count`    INT              NOT NULL DEFAULT 0 COMMENT '累计答错次数',
    `gmt_create`     DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`   DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_word` (`user_id`, `word_id`),
    KEY `idx_user_next` (`user_id`, `next_review_at`),
    KEY `idx_user_status` (`user_id`, `status`),
    KEY `idx_user_book` (`user_id`, `book_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='用户单词进度表（SM-2 调度核心）';

-- =============================================================================
-- 8. study_record 学习流水表（只增不改，统计与趋势的唯一事实来源）
-- =============================================================================
CREATE TABLE IF NOT EXISTS `study_record`
(
    `id`          BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED  NOT NULL COMMENT '用户 ID',
    `word_id`     BIGINT UNSIGNED  NOT NULL COMMENT '单词 ID',
    `session_id`  VARCHAR(64)      NOT NULL COMMENT '学习会话 ID',
    `action`      VARCHAR(20)      NOT NULL COMMENT '动作：NEW 新词学习 / REVIEW 复习 / RANDOM 随机学习',
    `quality`     TINYINT UNSIGNED NOT NULL COMMENT '质量分 0-5',
    `is_correct`  TINYINT UNSIGNED NOT NULL COMMENT '是否正确：1 是（quality >= 3）/ 0 否',
    `duration_ms` INT              NOT NULL DEFAULT 0 COMMENT '答题耗时（毫秒）',
    `gmt_create`  DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `gmt_create`),
    KEY `idx_user_word` (`user_id`, `word_id`),
    KEY `idx_session` (`session_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='学习流水表';

-- =============================================================================
-- 9. quiz_record 测试流水表
--    【重要】测试结果不参与 SM-2 调度，写入此表而非 user_word_progress。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `quiz_record`
(
    `id`          BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED  NOT NULL COMMENT '用户 ID',
    `word_id`     BIGINT UNSIGNED  NOT NULL COMMENT '单词 ID',
    `session_id`  VARCHAR(64)      NOT NULL COMMENT '测试会话 ID',
    `quiz_type`   VARCHAR(20)      NOT NULL COMMENT '题型：EN_TO_CN 英译中 / CN_TO_EN 中译英 / SPELLING 拼写',
    `user_answer` VARCHAR(200)     NOT NULL DEFAULT '' COMMENT '用户答案（拼写题存原样）',
    `is_correct`  TINYINT UNSIGNED NOT NULL COMMENT '是否正确：1 是 / 0 否',
    `gmt_create`  DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `gmt_create`),
    KEY `idx_session` (`session_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='测试流水表';

-- =============================================================================
-- 10. notebook 生词本表
-- =============================================================================
CREATE TABLE IF NOT EXISTS `notebook`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`    BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    `word_id`    BIGINT UNSIGNED NOT NULL COMMENT '单词 ID',
    `source`     VARCHAR(20)     NOT NULL DEFAULT 'MANUAL' COMMENT '来源：MANUAL 手动收藏 / FORGOTTEN 答错自动收录',
    `gmt_create` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_word` (`user_id`, `word_id`),
    KEY `idx_user_time` (`user_id`, `gmt_create`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='生词本表';

-- =============================================================================
-- 11. check_in 打卡表
--    uk_user_date 是并发打卡的幂等保障：重复插入必然冲突，捕获后按"已打卡"返回。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `check_in`
(
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`          BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    `check_date`       DATE            NOT NULL COMMENT '打卡日期',
    `new_count`        INT             NOT NULL DEFAULT 0 COMMENT '当日新学单词数',
    `review_count`     INT             NOT NULL DEFAULT 0 COMMENT '当日复习单词数',
    `duration_seconds` INT             NOT NULL DEFAULT 0 COMMENT '当日学习时长（秒）',
    `gmt_create`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次打卡时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_date` (`user_id`, `check_date`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='每日打卡表';

-- =============================================================================
-- 12. sys_log 操作日志表（只增不改，故无 gmt_modified）
--    detail 不含密码、令牌等敏感字段，写入前截断至 1000 字符。
-- =============================================================================
CREATE TABLE IF NOT EXISTS `sys_log`
(
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`    BIGINT UNSIGNED NULL     DEFAULT NULL COMMENT '操作人 ID，匿名操作为 NULL',
    `action`     VARCHAR(50)     NOT NULL COMMENT '操作类型：LOGIN/BOOK_CREATE/USER_DISABLE/CACHE_EVICT 等',
    `target`     VARCHAR(200)    NOT NULL DEFAULT '' COMMENT '操作目标：类名#方法名 或 资源 ID',
    `ip`         VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '来源 IP',
    `detail`     VARCHAR(1000)   NOT NULL DEFAULT '' COMMENT '结果摘要（耗时、错误信息），已脱敏',
    `gmt_create` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `gmt_create`),
    KEY `idx_action_time` (`action`, `gmt_create`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='操作日志表';

-- =============================================================================
-- 执行完成自检（可选）：应返回 12 行，且全部为 InnoDB / utf8mb4_0900_ai_ci
-- =============================================================================
SELECT TABLE_NAME      AS `表名`,
       ENGINE          AS `引擎`,
       TABLE_COLLATION AS `排序规则`,
       TABLE_COMMENT   AS `注释`
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'word_memory'
ORDER BY TABLE_NAME;
