# sql 目录说明

按顺序执行，全部可重复执行（脚本内使用 `IF NOT EXISTS` / `ON DUPLICATE KEY UPDATE`）。

| 文件 | 作用 | 说明 |
| --- | --- | --- |
| `01_schema.sql` | 建库 + 12 张表 | `word_memory`，utf8mb4_0900_ai_ci，InnoDB，无物理外键；`sys_user` 自增起点 1001 |
| `02_init_data.sql` | 初始化账号 | 一个 ADMIN 与一个 USER 演示账号，BCrypt cost=10；初始口令不入库，见部署文档，首次登录后必须改密 |
| `03_sample_words.csv` | 30 个手工样例词 | 用于快速验证导入接口，字段最简 |
| `04_seed_cet4.csv` | CET4 核心词 4544 条 | 供导入接口灌数据，带音标与例句，约 620KB |

## 执行方式

```bash
mysql -uroot -p --default-character-set=utf8mb4 < sql/01_schema.sql
mysql -uroot -p --default-character-set=utf8mb4 word_memory < sql/02_init_data.sql
```

`04_seed_cet4.csv` 通过接口导入（需管理员令牌）：

```bash
curl -X POST http://127.0.0.1:8080/api/word-import-tasks?bookId=1 \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@sql/04_seed_cet4.csv;type=text/csv"
```

CSV 表头固定为：`spelling,phonetic_uk,phonetic_us,definition,example_en,example_cn`。

## 数据来源与许可

`04_seed_cet4.csv` 由开源词库 **KyleBing/english-vocabulary** 的四级词表转换而来：

- 项目地址：https://github.com/KyleBing/english-vocabulary
- 许可：**BSD 3-Clause License**，Copyright (c) 2022-2026, KyleBing
- 转换方式：取原文件第 1 列（拼写）、第 2/3 列（英美音标）、第 4 列（词性 + 释义）、
  第 6 列（首个例句的英文与中文），按 `spelling` 去重后转成上述 6 列表头。

再分发本数据集时请保留上述版权与许可声明。

备选数据源（未使用，供后续扩充词书参考）：`skywind3000/ECDICT`
（英汉词典，约 340 万词条，含 CET4/CET6/考研/TOEFL/GRE 标签）。
