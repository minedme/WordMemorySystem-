# Word Memory System

单词记忆与间隔复习系统：按 SM-2 算法安排复习计划，提供新词学习、复习、随机学习三种模式，配套测验、生词本、打卡、统计与排行榜。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Spring Boot 4.2、Spring Security + JWT、MyBatis、PageHelper |
| 存储 | MySQL 8（业务数据）、Redis（会话、复习队列、缓存、幂等键） |
| 前端 | Vue 3、Vite 5、Pinia、Vue Router、Axios（无 UI 框架，样式自绘） |
| 算法 | SM-2 间隔重复，三档判断（不认识 1 / 模糊 3 / 认识 5） |

## 目录结构

```
src/main/java/com/ljw
├── algorithm       SM-2 算法实现
├── aspect          操作日志切面（异步落库 + 参数脱敏）
├── common          统一响应、异常、常量、上下文
├── config          Security / Redis / MyBatis / Jackson 配置
├── controller      16 个 REST 控制器，共 44 个接口
├── dto / vo        入参与出参
├── mapper          MyBatis 接口
└── service         业务实现
src/main/resources
├── mapper          MyBatis XML
├── application.yml        公共配置（口令全部走环境变量）
├── application-dev.yml    开发配置（口令走本地私密文件）
└── logback-spring.xml     异步滚动日志
frontend/src
├── api             接口封装
├── components      通用组件
├── layouts         布局
├── stores          Pinia（登录态、学习会话）
├── styles          设计令牌与全局样式
└── views           17 个页面
sql                 建表、初始化账号、CET4 种子词表
```

## 本地启动

### 1. 准备依赖

- JDK 17+
- MySQL 8、Redis 6+

### 2. 初始化数据库

```bash
mysql -uroot -p --default-character-set=utf8mb4 < sql/01_schema.sql
mysql -uroot -p --default-character-set=utf8mb4 word_memory < sql/02_init_data.sql
```

种子词表 `sql/04_seed_cet4.csv` 通过管理端导入接口写入（需管理员令牌），不要手工入库。

### 3. 配置本地口令

仓库内不保存任何口令与密钥。复制一份本地私密配置放到项目根目录：

```yaml
# application-dev-local.yml（已在 .gitignore 中，不会入库）
spring:
  datasource:
    password: "你的数据库密码"
app:
  jwt:
    secret: "至少 32 字节的随机串"
```

`application-dev.yml` 通过 `spring.config.import: optional:file:./application-dev-local.yml` 加载它并覆盖同名项。也可以用环境变量 `DB_PASSWORD` / `JWT_SECRET` 直接注入。

### 4. 启动后端

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
# 健康检查
curl http://localhost:8080/actuator/health
```

### 5. 启动前端

```bash
cd frontend
npm install
npm run dev     # http://localhost:5173，/api 反向代理到 8080
```

## 接口约定

- 统一响应：`{ code, message, data, timestamp }`，`code = 0` 表示成功
- 分页：`{ page, size, total, records }`，`page` 从 1 开始
- 认证：`Authorization: Bearer <token>`，登录态 7 天
- 状态码：新增 201、删除 204、参数错误 400、未登录 401、无权限 403、不存在 404、冲突 409

## 说明

- 测试用例与联调脚本不在本仓库中：`src/test/`、`scripts/`、`frontend/scripts/` 均被 `.gitignore` 排除。
- 初始化脚本只包含口令的 BCrypt 密文，初始口令请查阅部署文档，首次登录后必须修改。

<img width="3200" height="1747" alt="image" src="https://github.com/user-attachments/assets/ba073162-61ab-40ff-b5ae-26dc5753a2e6" />
<img width="3200" height="1743" alt="image" src="https://github.com/user-attachments/assets/8e2fbdc5-3796-4bb9-ad10-186d005ee182" />
<img width="3200" height="1801" alt="image" src="https://github.com/user-attachments/assets/aed44e0f-6fe9-4e5c-9371-e98ac5196681" />
<img width="3196" height="1757" alt="image" src="https://github.com/user-attachments/assets/c609dbbe-4cc9-4aa7-9e71-0fe519ae42b7" />
<img width="3199" height="1764" alt="image" src="https://github.com/user-attachments/assets/c0bd72a6-f6c1-4ad8-a291-fb9f978592a7" />

