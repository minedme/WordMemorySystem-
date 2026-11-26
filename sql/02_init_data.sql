-- =============================================================================
-- 单词记忆与间隔复习系统 —— 初始化数据
-- 对应文档：《开发设计文档》v2.0 第 7.16 节
--
-- 前置：先执行 01_schema.sql
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 word_memory < sql/02_init_data.sql
--
-- 账号说明（首次登录后必须立即改密）：
--   管理员与演示账号的初始口令不在仓库中出现，请查阅部署文档；
--   演示账号仅用于本地联调，生产环境必须删除。
--
-- 密文由 BCryptPasswordEncoder（cost=10）生成并已校验通过，
-- 严禁把明文密码写进代码或配置文件。
-- 本脚本可重复执行：已存在的账号不会被覆盖（冲突时不做任何修改）。
-- =============================================================================

USE `word_memory`;

-- -----------------------------------------------------------------------------
-- 1. 管理员账号
-- -----------------------------------------------------------------------------
INSERT INTO `sys_user` (`username`, `password`, `nickname`, `avatar`, `role`, `status`, `token_version`, `is_deleted`)
VALUES ('admin',
        '$2a$10$pERuJDQbsreh2APBQNCEi.JZZdRVciPABxpjvJbuAS2GDH.Rr7cGS',
        '系统管理员',
        '/avatar/default.png',
        'ADMIN',
        1,
        1,
        0)
ON DUPLICATE KEY UPDATE `id` = `id`;

-- -----------------------------------------------------------------------------
-- 2. 普通用户（联调用，生产环境请删除本节）
-- -----------------------------------------------------------------------------
INSERT INTO `sys_user` (`username`, `password`, `nickname`, `avatar`, `role`, `status`, `token_version`, `is_deleted`)
VALUES ('student',
        '$2a$10$vhoy7iaozUpr0WKX/uIkXe0viDyMjHDZeHdK./snbK2ojrRyNxMHi',
        '演示用户',
        '/avatar/default.png',
        'USER',
        1,
        1,
        0)
ON DUPLICATE KEY UPDATE `id` = `id`;

-- -----------------------------------------------------------------------------
-- 说明
--   1. 词书分类（CET4/CET6/KY/IELTS/TOEFL/GRE）是封闭集合，由后端枚举 + 前端常量维护，
--      不建字典表 —— 建表反而增加一次无意义的关联查询与维护成本。
--   2. 示例词书与单词通过 `sql/03_sample_words.csv` 走导入接口写入（P3 阶段实现），
--      不在此脚本中硬编码，避免与导入逻辑产生两套数据口径。
-- -----------------------------------------------------------------------------

-- 自检：确认两个账号已就位（password 字段只应看到 $2a$ 开头的密文）
SELECT `id`, `username`, `nickname`, `role`, `status`, `token_version`
FROM `sys_user`
WHERE `username` IN ('admin', 'student')
ORDER BY `id`;
