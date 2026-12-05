# ADR-005：qbank 采用 JPA 并与 P0 JDBC 地基并存

| 字段 | 内容 |
| --- | --- |
| 编号 | ADR-005 |
| 标题 | qbank（T3/T4）采用 Spring Data JPA；P0 的 JDBC 地基保留为数据源与 schema 初始化，二者共用同一数据源 |
| 状态 | 提议（待评审） |
| 日期 | 2026-12-05 |
| 决策者 | 李昕彤（集成与契约 / Spec Owner） |
| 评审人 | 孙宇萱（qbank Reviewer） |
| 关联需求 | `spec/contract-v0.1.md` §2.1–2.2；`spec/module-01-qbank.md` FR-1/FR-2；`plans/mvp1-plan.md` T3、T4 |
| 关联 Issue | #92（依赖 #79；影响 #40、#41） |

## 背景

- 第 11 周 P0 地基（#79 / PR #80）采用 `spring-boot-starter-jdbc`：`DatabaseConfig` 在 `dev` / `demo` 下手动装配 Hikari 数据源，`schema.sql` 与 seed 在启动时执行。该方案满足「无 MySQL 时 CI 仍可启动」的约束。
- T3（#40 / PR #85）与 T4（#41 / PR #87）的实现按 JPA 注解（`jakarta.persistence.*`）与 Lombok 编写，但 `pom.xml` 未包含 `spring-boot-starter-data-jpa`、`lombok`，导致两个 PR 均无法编译；同时依 `agent-rules.md` NR-5.2，新增依赖须先经 ADR 批准。
- 持久层方案未定，T3/T4 的整改无法收口：改 JDBC 需重写实体、Repository 与 Service，T4 的检查点无法保住；改 JPA 则需补依赖与数据源边界，否则默认 profile（无 MySQL）启动失败。
- 不决策的后果：T3/T4 持续阻塞，exam（T5–T7）与 grading（T8–T12）没有可用题目与试卷链路，第 11 周验收无法演示。

## 决策

**qbank 模块（T3/T4）采用 Spring Data JPA；P0 的 JDBC 接入保留不动，作为数据源装配与 schema/seed 初始化的基础设施。二者共用同一个数据源，不引入第二套连接。**

具体条款：

1. **依赖**：`pom.xml` 新增 `spring-boot-starter-data-jpa` 与 `lombok`（`provided`/默认编译期）。仅加一处，先 rebase 到 #80 分支再改，避免与 #80 的 `pom.xml` 冲突。新增依赖以本 ADR 作为 NR-5.2 的批准依据。
2. **数据源唯一**：`DatabaseConfig` 仍是 `dev` / `demo` 下唯一的 `DataSource` 提供者（Hikari，`app.db.*`）。JPA 的 `EntityManagerFactory` 与事务管理器使用这个 `DataSource`，不另建连接池、不引入第二数据库。
3. **profile 边界**：
   - 默认 / `test` profile：不装配数据源，且排除 `DataSourceAutoConfiguration`、`HibernateJpaAutoConfiguration`、`JpaRepositoriesAutoConfiguration`（Boot 4 的实际包名以实现时为准），保证 CI 与无库环境可启动。
   - `dev` / `demo` profile：将上述排除项覆盖为空，恢复 JPA 自动配置，由 `DatabaseConfig` 提供 `DataSource`。
   - 实现方式从 `@SpringBootApplication(exclude = ...)` 的静态排除改为 `application.yml` 的 `spring.autoconfigure.exclude`，并在 `application-dev.yml` / `application-demo.yml` 中覆盖为空；不得两处重复配置。
4. **代码归属与扫描**：实体、Repository、Service、Controller 全部位于 `com.aiexam.modules.qbank.*`（主类 `com.aiexam.AiExamApplication` 的扫描范围内）。禁止再出现 `com.exam.*`。
5. **事务**：写操作使用 Spring `@Transactional`，不手工管理连接；状态流转（如 `DRAFT → ACTIVE`）使用条件更新语义，避免先查后写。
6. **混合查询**：qbank 内确需聚合/统计且用 JPQL 表达不自然的查询，允许使用 `JdbcTemplate`，但必须复用同一 `DataSource`；不得为绕开 JPA 另建连接或第二持久化框架。
7. **测试策略**：Controller 用 `@WebMvcTest` + `@MockitoBean`（Boot 4 注解），Service 用 Mockito 单元测试；CI 不连 MySQL。需要真实数据库的验证放在 `dev` / `demo` 手动执行，并在 PR 附证据。
8. **适用范围**：本 ADR 只批准 qbank 使用 JPA。exam / grading 仍以 JDBC 为默认；若后续模块也要引入 JPA，沿用本 ADR 的边界条款并在 PR 中引用，不再单独决策。

## 备选方案

| 方案 | 优点 | 缺点 | 未采用原因 |
| --- | --- | --- | --- |
| A. 批准 qbank 用 JPA（**采用**） | T3/T4 现有代码保留，改动最小；关系映射与事务由框架承担；按契约实体建模直观 | 与 P0 的 JDBC 并存，团队需理解两套写法；默认 profile 必须显式排除 JPA 自动配置 | — |
| B. 统一改 JDBC | 全项目一种持久层，配置最简单 | T3/T4 的实体、Repository、Service 全部重写；T4 检查点无法保住；本周验收风险最高 | 返工成本与进度风险不可接受 |
| C. 统一改 JPA（含 P0） | 长期一致 | 需重写 `DatabaseConfig` 与 schema 初始化，动到已通过评审的地基，且 #80 正待复审 | 把稳定地基变成风险点，收益不足 |
| D. 引入 MyBatis / 其他 ORM | 灵活 | 技术栈外依赖；需另写 ADR 与学习成本 | 违反 `context.md` 技术栈约束 |

## 后果

### 正面影响

- T3/T4 无需重写，整改可聚焦在包名、依赖、异常映射与测试真实性上，最快恢复关键路径。
- 数据源仍是单一 Hikari 连接池，`schema.sql` / seed 的初始化方式不变，演示环境行为可预测。
- 依赖审批有据可查（本 ADR），后续评审可直接引用，不再逐个争论「能不能加 JPA」。

### 负面影响 / 代价

- 项目内同时存在 JPA 与 `JdbcTemplate` 两种数据访问方式，新成员需要知道「qbank 用 JPA、其余默认 JDBC」这条边界。
- JPA 自动配置依赖 `DataSource`，默认 profile 必须保持排除，否则 CI 与无库环境启动失败；这条最容易在后续改动中被破坏。
- 实体关联（如 `Question` ↔ `RubricItem`）配置错误会在启动期暴露，需要真实启动验证，切片测试覆盖不到。
- Lombok 引入注解处理，IDE 与编译器需保持一致配置。

### 后续需要完成的事项

- [ ] `pom.xml` 增加 `spring-boot-starter-data-jpa`、`lombok`（rebase 到 #80 后一次性完成）。
- [ ] 将 `@SpringBootApplication` 的静态排除迁移到 `application.yml`，并在 `application-dev.yml` / `application-demo.yml` 覆盖为空。
- [ ] #85 / #87 按 `docs/review/pr-85-fix-plan.md` 补齐包迁移、实体关联、异常映射与真实测试。
- [ ] 在 `docs/db-setup.md` 补充「默认 profile 排除 JPA 自动配置」的说明，避免演示时误判。
- [ ] 第 11 周验收前，用 `dev` / `demo` 各启动一次并留存证据（建题 201、激活 200、组卷 201）。

## 关联需求 / Issue

- 需求：`spec/contract-v0.1.md` §2.1–2.2；`spec/module-01-qbank.md` FR-1/FR-2；`plans/mvp1-plan.md` T3、T4
- Issue：#92（依赖 #79；影响 #40、#41）
- 相关 ADR：ADR-001（试卷快照）、ADR-004（试卷生命周期写路径）；与 ADR-003 无直接关系