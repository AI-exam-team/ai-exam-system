# ADR-005：qbank 采用 JPA 并与 P0 JDBC 地基并存

| 字段 | 内容 |
| --- | --- |
| 编号 | ADR-005 |
| 标题 | qbank（T3/T4）采用 Spring Data JPA；P0 的 JDBC 地基保留为数据源与 schema 初始化，二者共用同一数据源 |
| 状态 | 已接受（2026-12-05 周裔在 PR #93 正式评审通过） |
| 日期 | 2026-12-05 |
| 决策者 | 李昕彤（集成与契约 / Spec Owner） |
| 评审人 | 周裔（qbank Reviewer，正式评审） |
| 关联需求 | `spec/contract-v0.1.md` §2.1–2.2；`spec/module-01-qbank.md` FR-1/FR-2；`plans/mvp1-plan.md` T3、T4 |
| 关联 Issue | #92（依赖 #79；影响 #40、#41） |

## 背景

- 第 11 周 P0 地基（#79 / PR #80）采用 `spring-boot-starter-jdbc`：`DatabaseConfig` 在 `dev` / `demo` 下手动装配 Hikari 数据源，`schema.sql` 与 seed 在启动时执行。该方案满足「无 MySQL 时 CI 仍可启动」的约束。
- T3（#40 / PR #85）与 T4（#41 / PR #87）的实现按 JPA 注解（`jakarta.persistence.*`）与 Lombok 编写，但 `pom.xml` 未包含 `spring-boot-starter-data-jpa`、`lombok`，导致两个 PR 均无法编译；同时依 `agent-rules.md` NR-5.2，新增依赖须先经 ADR 批准。
- 持久层方案未定，T3/T4 的整改无法收口：改 JDBC 需重写实体、Repository 与 Service，T4 的检查点无法保住；改 JPA 则需补依赖与数据源边界，否则默认 profile（无 MySQL）启动失败。
- 现有 `AuthIT` 是**默认 profile 的全量上下文测试**（不连库）。引入 qbank 的 `@Service` + `JpaRepository` 后，若默认 profile 只排除 JPA 自动配置而不处理 Bean 装配，上下文会因缺少 Repository Bean 启动失败；这条必须在方案里一并解决。
- 不决策的后果：T3/T4 持续阻塞，exam（T5–T7）与 grading（T8–T12）没有可用题目与试卷链路，第 11 周验收无法演示。

## 决策

**qbank 模块（T3/T4）采用 Spring Data JPA；P0 的 JDBC 接入保留不动，作为数据源装配与 schema/seed 初始化的基础设施。二者共用同一个数据源，不引入第二套连接。**

具体条款：

### 1. 依赖与合并顺序

- 依赖只在 **T3（#85）** 添加一次：T3 先 rebase 到 #80 分支顶端，再改 `pom.xml`；T4（#87）rebase T3 的依赖提交后开发，不得各自添加一遍。
- ADR 分支（#92）只改文档，不动 `pom.xml`，保证 ADR 可按期合并；新增依赖以本 ADR 作为 NR-5.2 的批准依据。
- 依赖片段：

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
  <groupId>org.projectlombok</groupId>
  <artifactId>lombok</artifactId>
  <scope>provided</scope>
</dependency>
```

- 两个依赖**不写 `<version>`**，由 `spring-boot-starter-parent` 4.1.3 的 BOM 管理（Lombok 当前为 1.18.48）。
- Lombok 可用性以 CI 为准：CI 使用 JDK 21（temurin），合并门槛为 `mvn -B -DskipTests compile` 通过。本机若使用更高版本 JDK，不作为判定依据。

### 2. 数据源唯一

- `DatabaseConfig` 仍是 `dev` / `demo` 下唯一的 `DataSource` 提供者（Hikari，`app.db.*`）。JPA 的 `EntityManagerFactory` 与事务管理器使用这个 `DataSource`，不另建连接池、不引入第二数据库、不配置 `spring.datasource.*`。
- `dev` / `demo` 恢复 `DataSourceAutoConfiguration` 不会产生第二个连接池：该自动配置带 `@ConditionalOnMissingBean(DataSource.class)`，会因 `DatabaseConfig` 已声明 `DataSource` 而回退；验收时检查启动日志只有一个 `ai-exam-db` 池。
- `dev` / `demo` 设置 `spring.jpa.open-in-view=false`、`spring.jpa.hibernate.ddl-auto=none`。`schema.sql` 是唯一建表来源，JPA 不得建表或改表。
  - 不使用 `validate`：`schema.sql` 由 `ApplicationRunner` 在 `EntityManagerFactory` 创建之后执行，新库首次启动时 `validate` 会因表不存在而失败。
  - 映射漂移通过 `dev` / `demo` 的真实接口调用暴露，并在 PR 附证据。

### 3. profile 边界

#### 3.1 自动配置排除

在 `application.yml` 中追加**条件文档**，仅在 `dev` / `demo` 之外生效：

```yaml
# 追加在现有 application.yml 末尾
---
spring:
  config:
    activate:
      on-profile: "!dev & !demo"
  autoconfigure:
    exclude:
      - org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration
      - org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration
      - org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration
```

- 不采用「`application-dev.yml` 写 `exclude: []` 覆盖」的做法：profile 专属配置无法可靠清空列表（空列表不产生索引键，会回落到 `application.yml` 的排除项）。条件文档从源头让 `dev` / `demo` 不匹配，结果确定。
- `application-dev.yml` / `application-demo.yml` 不再出现 `spring.autoconfigure.exclude`，避免两处配置。
- 删除 `AiExamApplication` 上的静态 `@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)`：静态排除无法被 profile 恢复，保留会与 YAML 形成两处配置。
- Boot 4 已按模块拆分自动配置，上述类名以实现时 jar 内 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 的全名为准；`DataSourceAutoConfiguration` 的包名已在 #80 代码中确认。

#### 3.2 qbank Bean 装配边界

默认 profile 下 Repository Bean 不存在，因此：

- qbank 中**直接或间接依赖 Repository / DataSource 的 Bean**（`@Service`、`@RestController`、相关 `@Configuration`）一律加 `@Profile({"dev", "demo"})`。默认 profile 只保留无持久化依赖的骨架（如 auth、健康检查），`AuthIT` 因此仍可在 CI 启动。
- qbank 的 `@WebMvcTest` 切片测试加 `@ActiveProfiles("dev")`；`@WebMvcTest` 不加载 `DatabaseConfig`，不会连接 MySQL。
- 后续 exam 模块若注入 qbank 服务，同样受本规则约束；否则默认上下文会再次因缺少 Bean 启动失败。

### 4. 代码归属与扫描

实体、Repository、Service、Controller 全部位于 `com.aiexam.modules.qbank.*`（主类 `com.aiexam.AiExamApplication` 的扫描范围内）。禁止再出现 `com.exam.*`；迁包执行「先建新、再删旧」，不得先删后补。

### 5. 事务

写操作使用 Spring `@Transactional`，不手工管理连接；状态流转（如 `DRAFT → ACTIVE`）使用条件更新语义，避免先查后写。

### 6. 混合查询

qbank 内确需聚合/统计且用 JPQL 表达不自然的查询，允许使用 `JdbcTemplate`，但必须复用同一 `DataSource`；不得为绕开 JPA 另建连接或第二持久化框架。

### 7. 测试策略

- **Controller**：`@WebMvcTest` + `@MockitoBean`（Boot 4 注解）+ `@ActiveProfiles("dev")`；Service 依赖全部 mock，不加载 `DatabaseConfig`。
- **Service**：Mockito 单元测试，手动构造被测对象，不启动 Spring 上下文。
- **全量上下文守卫**：新增 `DefaultProfileContextIT`（不加 profile；按 `AuthIT` 的方式用运行时随机值注入 ≥32 字节的 JWT 测试密钥，不写死密钥），断言上下文可启动，且 `DataSource`、`EntityManagerFactory` 的 Bean 数量均为 0。这是「默认 profile 排除生效」的可执行证据，防止后续改动让 CI 尝试连库。
- **不引入** `@DataJpaTest`、Testcontainers、H2：`@DataJpaTest` 需要真实数据源，H2 会引入新依赖并与 MySQL 方言/原生 SQL 产生差异；Repository 映射与原生查询放到 `dev` / `demo` 实测并附证据。
- **CI**：仍执行 `mvn -B verify`；workflow 不启动 MySQL 服务、不注入 `DB_*` 环境变量。需要真实数据库的验证在 `dev` / `demo` 手动执行。

### 8. 适用范围

本 ADR 只批准 qbank 使用 JPA。exam / grading 仍以 JDBC 为默认；若后续模块也要引入 JPA，沿用本 ADR 的边界条款并在 PR 中引用，不再单独决策。

## 评审反馈处理（2026-12-05）

> 正式评审人调整为周裔（@causalwill）。下表保留孙宇萱在群聊中的方向确认与周裔的实现可行性意见，正式结论仍以 PR Review 为准。

| 反馈 | 来源 | 处理 |
| --- | --- | --- |
| 技术方向无异议；第 1、3、4、6 条同意；第 2 条需看实现细节 | 孙宇萱 | 见 3.1（条件文档与排除方式）、3.2（默认 profile 的 Bean 装配边界） |
| 第 5 条需看测试实现细节 | 孙宇萱 | 见条款 7（切片测试 profile、Mockito 边界、全量上下文守卫） |
| 必须验证默认 / `test` profile 排除生效，防止 CI 启动连库 | 周裔 | `DefaultProfileContextIT` 断言无 `DataSource` / `EntityManagerFactory`；CI 不注入 `DB_*` |
| 依赖合并顺序与 #80 对齐 | 周裔 | 见条款 1：ADR 不改 pom；T3 在 #80 顶端唯一添加，T4 rebase |
| Lombok 版本需在 CI 编译环境验证 | 周裔 | 版本由 Boot BOM 管理（1.18.48）；CI JDK 21 执行 `mvn -B -DskipTests compile` 作为门槛 |

> 群聊「确认」只代表方案通过，正式评审结论以 PR Review 为准。

**正式评审结论**：周裔（@causalwill）于 2026-12-05 在 PR #93 对提交 `4a55359` 评审通过（"同意合并"）；孙宇萱保留方向确认。本 ADR 状态由「提议」更新为「已接受」。

## 备选方案

| 方案 | 优点 | 缺点 | 未采用原因 |
| --- | --- | --- | --- |
| A. 批准 qbank 用 JPA（**采用**） | T3/T4 现有代码保留，改动最小；关系映射与事务由框架承担；按契约实体建模直观 | 与 P0 的 JDBC 并存，团队需理解两套写法；默认 profile 需同时排除自动配置与 qbank 持久化 Bean | — |
| B. 统一改 JDBC | 全项目一种持久层，配置最简单 | T3/T4 的实体、Repository、Service 全部重写；T4 检查点无法保住；本周验收风险最高 | 返工成本与进度风险不可接受 |
| C. 统一改 JPA（含 P0） | 长期一致 | 需重写 `DatabaseConfig` 与 schema 初始化，动到已通过评审的地基，且 #80 正待复审 | 把稳定地基变成风险点，收益不足 |
| D. 引入 MyBatis / 其他 ORM | 灵活 | 技术栈外依赖；需另写 ADR 与学习成本 | 违反 `context.md` 技术栈约束 |
| E. 测试引入 H2 / Testcontainers 让全量上下文连库 | CI 可覆盖 Repository | 新增依赖与方言差异；Testcontainers 依赖 Docker；MySQL 原生 SQL 在 H2 上不可靠 | 与「CI 不连 MySQL、不新增未批准依赖」冲突 |

## 后果

### 正面影响

- T3/T4 无需重写，整改可聚焦在包名、依赖、异常映射与测试真实性上，最快恢复关键路径。
- 数据源仍是单一 Hikari 连接池，`schema.sql` / seed 的初始化方式不变，演示环境行为可预测。
- 依赖审批有据可查（本 ADR），后续评审可直接引用，不再逐个争论「能不能加 JPA」。
- 「默认 profile 无库启动」由可执行测试守卫，不再依赖口头约定。

### 负面影响 / 代价

- 项目内同时存在 JPA 与 `JdbcTemplate` 两种数据访问方式，新成员需要知道「qbank 用 JPA、其余默认 JDBC」这条边界。
- 默认 profile 不注册 qbank 业务 Bean，本地无库启动时 qbank 接口为 404；这是刻意行为，完整功能必须用 `dev` / `demo`。
- qbank 的 Controller / Service 需要额外 `@Profile` 注解，后续 exam 注入 qbank 服务时也要遵守同一规则。
- Repository 的原生 SQL 与实体映射无法在 CI 自动覆盖，只能靠 `dev` / `demo` 验收证据。
- Lombok 引入注解处理，IDE 与编译器需保持一致配置。

### 后续需要完成的事项

- [ ] T3 从 #80 顶端 rebase 后一次性添加 `spring-boot-starter-data-jpa`、`lombok`；T4 rebase 该提交；ADR 分支不改 pom。
- [ ] 删除 `AiExamApplication` 的静态排除，改为 `application.yml` 的 `on-profile: "!dev & !demo"` 条件文档；`dev` / `demo` 配置文件不写 `spring.autoconfigure.exclude`。
- [ ] qbank 依赖持久化的 Controller / Service 加 `@Profile({"dev", "demo"})`；qbank 的 `@WebMvcTest` 加 `@ActiveProfiles("dev")`。
- [ ] 新增 `DefaultProfileContextIT`：默认 profile 启动成功，且无 `DataSource` / `EntityManagerFactory` Bean（JWT 测试密钥用运行时随机值注入）。
- [ ] #85 / #87 按 `docs/review/pr-85-fix-plan.md` 补齐包迁移、实体关联、异常映射与真实测试。
- [ ] 在 `docs/db-setup.md` 补充「默认 profile 排除 JPA 自动配置、qbank Bean 仅在 dev/demo 注册」的说明，避免演示时误判。
- [ ] 第 11 周验收前，用 `dev` / `demo` 各启动一次并留存证据（建题 201、激活 200、组卷 201；启动日志仅一个 `ai-exam-db` 池）。

## 验证方式

| 验证项 | 方式 | 成功标准 |
| --- | --- | --- |
| 默认 profile 无库启动 | CI `mvn -B verify`（无 MySQL 服务、无 `DB_*`）+ `DefaultProfileContextIT` | 上下文启动成功；`DataSource`、`EntityManagerFactory` Bean 数为 0 |
| `dev` / `demo` 真正可用 | 本地 `--spring.profiles.active=dev`（`demo` 同）连接 MySQL | 应用启动；建题 201、激活 200、组卷 201；日志仅一个 Hikari 池 |
| Lombok 在 CI 可用 | CI JDK 21 执行 `mvn -B -DskipTests compile` | 编译通过，无注解处理错误 |
| 依赖只加一处 | 检索 `pom.xml` 与提交记录 | 仅 T3 提交包含两个依赖；T4 无重复 |
| 包名合规 | 检索 `com.exam.` | 0 处 |
| CI 不连 MySQL | 检查 `.github/workflows/ci.yml` | 无 MySQL service，无 `DB_*` 环境变量 |

## 关联需求 / Issue

- 需求：`spec/contract-v0.1.md` §2.1–2.2；`spec/module-01-qbank.md` FR-1/FR-2；`plans/mvp1-plan.md` T3、T4
- Issue：#92（依赖 #79；影响 #40、#41）
- 相关 ADR：ADR-001（试卷快照）、ADR-004（试卷生命周期写路径）；与 ADR-003 无直接关系