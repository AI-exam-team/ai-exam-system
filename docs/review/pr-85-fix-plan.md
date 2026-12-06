# PR #85 整改清单与结对安排（T3 建题+评分点）

| 项目 | 内容 |
| --- | --- |
| PR | #85 `T3 建题+评分点` |
| 分支 | `feature/issue-40-question-rubric` |
| 作者 | 周裔（@causalwill） |
| 关联 Issue | #40（T3）；依赖 #39（T1）、#42（T2） |
| 当前结论 | 阻塞（不可合并） |
| 文档负责人 | 李昕彤（组长 / 集成与契约） |
| 日期 | 2026-12-05 |
| 用途 | 记录 PR #85 的堵点、整改项、结对分工与完成标准；不替代评审记录 |

> 说明：本文件是整改计划，不是评审结论。正式评审记录仍由评审人写入 `docs/review/pr-85.md` 并在 PR 页面提交 Review。

---

## 1. 目标

在不返工 T4 的前提下，让 PR #85 达到可合并状态：

1. `mvn -B verify` 编译与测试通过，CI 全绿。
2. T3 最小闭环可用：建题 201、默认 `DRAFT`、可流转 `ACTIVE`；AC-2/AC-3 两类 409 有真实测试。
3. 身份、角色、异常映射与项目现有 `AuthIT` / `PaperController` 模式一致。
4. 测试证明的是业务逻辑，不是 mock 自己抛异常。
5. PR 描述、测试证据、AI 使用说明与实际代码一致。

---

## 2. 堵点清单与整改项

### 2.1 P0：编译阻塞（不修则 CI 必红）

| # | 问题 | 位置 | 整改动作 | 责任人 |
| --- | --- | --- | --- | --- |
| C1 | `QuestionCreateReq` 缺少 `package` 声明，类落在默认包 | `QuestionCreateReq.java:1` | 增加 `package com.aiexam.modules.qbank.dto.request;` | 周裔 |
| C2 | 全部新增代码在 `com.exam.qbank.*`，不在 `@SpringBootApplication` 扫描范围 | 15 个新增文件 | 整体迁到 `com.aiexam.modules.qbank.*`，删除 `com/exam` 目录 | 周裔 |
| C3 | Service 调用 `getSortOrder()`，DTO 字段实际是 `order` | `QbankServiceImpl.java:58、97` | DTO 对外按 contract 使用 `order`；Service 改 `getOrder()`；响应字段同步为 `order` | 周裔 |
| C4 | `pom.xml` 缺 JPA、Lombok、`spring-security-core` | `pom.xml` | 先完成第 3 节持久层决策；若批准 JPA，补 `spring-boot-starter-data-jpa`、`lombok`；403 优先用 `ResponseStatusException` 或自定义异常，避免再加 security-core | 李昕彤 / 周裔 |
| C5 | 测试引用不存在的 `QuestionController`、不存在的 `com.aiexam.modules.qbank.*` 类；`@MockBean` 在 Boot 4 已删除；`@WebMvcTest` 包已迁移 | `QuestionControllerIT.java:20-29、44、52` | 改为 `@WebMvcTest(QbankController.class)`、`@MockitoBean`、`org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`；import 改为实际包 | 周裔 |

### 2.2 P0：启动与运行链路阻塞

| # | 问题 | 位置 | 整改动作 | 责任人 |
| --- | --- | --- | --- | --- |
| R1 | `@OneToMany(mappedBy="questionId")` 指向普通字段，`RubricItem` 无 `@ManyToOne`，Hibernate 启动校验失败 | `Question.java:48` | 建立 `@ManyToOne` + `@JoinColumn(name="question_id")` 双向关联，或去掉无效 `mappedBy` 改为显式查询 | 周裔 |
| R2 | 建题时新建 `RubricItem` 未设置 `questionId`，违反 `rubrics.question_id NOT NULL` | `QbankServiceImpl.java:54-61` | 保存题目后回填 `questionId`，或通过双向关联由 JPA 维护外键 | 周裔 |
| R3 | Controller 用 `Principal` 取身份，但 `JwtAuthenticationFilter` 只设置 `AUTH_USER_ATTRIBUTE`，未填充 SecurityContext/Principal，运行时为 null | `QbankController.java:24、30、36` | 改为 `@RequestAttribute(JwtAuthenticationFilter.AUTH_USER_ATTRIBUTE) User user`，参照 `PaperController` | 周裔 |
| R4 | 无 TEACHER 角色校验，学生 token 也可建题/改题 | `QbankController.java` | 增加 `user.role() != Role.TEACHER` 时返回 403 `FORBIDDEN` | 周裔 |
| R5 | `BusinessConflictException`、403、404 均未映射，全部变 500 | `GlobalExceptionHandler.java` | 补 409 / 403 / 404 / 400 四类 handler，响应体统一 `ApiError(code, message)` | 周裔 |
| R6 | `findById(...).orElseThrow()`、`QuestionType.valueOf()` 抛 RuntimeException，返回 500 | `QbankServiceImpl.java:69、103` | 不存在返回 404 `QUESTION_NOT_FOUND`；`type` 改为枚举字段让 Jackson 返回 400，或捕获后返回 `VALIDATION_ERROR` | 周裔 |

### 2.3 P1：业务一致性

| # | 问题 | 位置 | 整改动作 | 责任人 |
| --- | --- | --- | --- | --- |
| B1 | 只改 `totalScore` 不传 rubric 会绕过分值一致性校验 | `QbankServiceImpl.java:106` | 更新总分时必须同时校验现有 rubric 或请求 rubric 之和 | 周裔 |
| B2 | 传 rubric 但不传 `totalScore` 时 `sum != req.getTotalScore()` 空指针 | `QbankServiceImpl.java:83` | `totalScore` 为空时使用题目现总分，或返回 400 要求同时提供 | 周裔 |
| B3 | 空 rubric 被静默忽略，违反 FR-2「至少 1 个评分点」 | `QbankServiceImpl.java:81` | 显式返回 400/409；更新时至少保留 1 个评分点 | 周裔 |
| B4 | 没有 `DRAFT → ACTIVE` 流转接口，T4 无法取得 ACTIVE 题目 | 缺失 | 在 #40 补受控命令，建议 `PUT /api/v1/questions/{id}/activate`：仅本人、仅 `DRAFT → ACTIVE`、返回 200；先写进 #40/spec 说明 | 周裔 / 李昕彤确认契约 |
| B5 | 评分点/总分没有下界校验，负分会由数据库 CHECK 拒绝并以 500 暴露 | DTO / Service | `@Positive` / `@Min(0)`；`score >= 0`、`totalScore > 0` | 周裔 |

### 2.4 P0：测试与证据

| # | 问题 | 位置 | 整改动作 | 责任人 |
| --- | --- | --- | --- | --- |
| T1 | 409 用例是 mock Service 自己 `thenThrow` 再断言，未验证真实校验 | `QuestionControllerIT.java` | 保留 Controller 切片测试只测路由/状态码；真实业务规则放到 Service 单元测试 | 周裔 |
| T2 | 无 Service 单元测试，权限、锁题、部分更新均未覆盖 | 缺失 | 新增 `QbankServiceImplTest`（Mockito）：AC-2、AC-3、权限 403、锁题 409、部分更新、空 rubric | 周裔 |
| T3 | Controller 测试用 `principal()`，与真实 `@RequestAttribute` 模式不符 | `QuestionControllerIT.java` | 使用 `.requestAttr(AUTH_USER_ATTRIBUTE, user)` 注入身份；`addFilters=false` 保留 | 周裔 |
| T4 | PR 描述称「Service 单元测试通过、IT 覆盖权限/锁题」，与 diff 不符 | PR 正文 | 删除不实描述，提交真实命令与输出；补充测试证据表（分支/commit/命令/结果/AC 对应） | 周裔 |
| T5 | 无 `docs/review/pr-85.md`、无 Agent 评审记录 | 仓库 | 评审后在 `docs/review/pr-85.md` 落评审记录；PR 页面提交 Review | 孙宇萱 / 李昕彤 |

### 2.5 P2：流程与范围

| # | 问题 | 整改动作 | 责任人 |
| --- | --- | --- | --- |
| P1 | 19 个提交、含重复枚举新增与畸形路径删除提交 | 合并前 squash；提交信息改 `type(scope): summary` | 周裔 |
| P2 | 锁题、查询、更新等超出 T3 最小 DoD | 保留但不阻塞主链；若时间不足，锁题/查询拆到后续 PR | 周裔 / 李昕彤 |
| P3 | PR 未 rebase 到最新 #80 分支，pom/配置可能冲突 | 基于 #80 分支联调（允许未合并联调），#80 合入后 rebase | 周裔 |
| P4 | 未关联完整 AC 表 | PR 首行 `Closes #40`；列出 AC-1/2/3 与测试对应关系 | 周裔 |

---

## 3. 持久层决策（必须先拍板）

| 方案 | 内容 | 代价 | 风险 | 建议 |
| --- | --- | --- | --- | --- |
| A（推荐） | 批准 qbank 使用 JPA | 补一页 ADR（新依赖审批）；pom 加 `spring-boot-starter-data-jpa`、`lombok` | 与 P0 #80 的 JDBC 并存；默认 profile 排除 `DataSourceAutoConfiguration`，需在 dev/demo 恢复；CI 继续用切片测试/单测不连库 | T3、T4 现有代码都按 JPA 编写，保留成本最低 |
| B | 统一改 JDBC | T3/T4 的 Entity、Repository、Service 重写 | 今晚 T4 检查点大概率保不住 | 仅在 JPA 无法获批时采用 |

**决策点：2026-12-05 10:00 前由李昕彤确认。** 若选 A：

1. 新增 ADR（或 ADR 附录）记录「qbank 采用 JPA」及与 P0 JDBC 并存的边界。
2. pom 依赖只加一处，避免与 #80 的 pom 冲突；先 rebase 到 #80 分支联调。
3. `application.yml` 的 `DataSourceAutoConfiguration` 排除只作用于默认/test profile；dev/demo 需恢复 JPA 数据源。
4. CI 不连库：Controller 用 `@WebMvcTest`，Service 用 Mockito 单测。

---

## 4. 范围收缩（保 T4）

T3 本次只交：

- 建题：`POST /api/v1/questions`，201，默认 `DRAFT`。
- 两类 409：`RUBRIC_DESCRIPTION_VAGUE`、`RUBRIC_SCORE_MISMATCH`。
- 激活：`DRAFT → ACTIVE`（路径在 #40 确认）。
- 更新校验：权限、404、分值一致性。
- 测试：Service 单元测试 + Controller 切片测试。

可后置（不阻塞 T4）：

- 查询本人题目列表。
- 锁题规则 `QUESTION_ALREADY_USED` 的完整测试。
- 更细的排序/分页/筛选。

> 若后置，PR 描述必须写明「范围收缩原因」，并在 #40 留后续 Issue/待办，不得默默删需求。

---

## 5. 结对安排

| 角色 | 人 | 职责 | 边界 |
| --- | --- | --- | --- |
| 作者 / 修改人 | 周裔 @causalwill | 所有代码修改、测试、PR 描述更新、rebase/squash | 只改自己分支，不直接动 #80 |
| 决策 / 结对 | 李昕彤 @Eternity1022 | 10:00 前定持久层；陪跑编译与包迁移；协调 #80；最终合并门禁 | 结对修改不替代 non-author 评审 |
| 独立评审人 | 孙宇萱 @sun-yx24 | 按检查清单评审、核对测试真实性、提交 Review | **不改代码**，保持评审独立性；若参与修改则换左恩东评审 |
| 不抽人 | 钱斓轩 / 王麒博 / 左恩东 | 继续 T5–T7 与 grading 关键路径 | 除非周裔主动求助，不抽调 |

### 建议时间线（12/05）

| 时间 | 事项 | 产出 |
| --- | --- | --- |
| 09:30–10:00 | 李昕彤、周裔、孙宇萱 15 分钟决策会 | JPA/JDBC 结论；若 JPA，ADR 负责人 |
| 10:00–12:00 | 周裔 + 李昕彤结对：迁包、package、getOrder、pom | 本地 `mvn -B verify` 编译通过 |
| 12:00–14:00 | 周裔：实体关联、身份/角色、异常 handler、激活接口 | 应用可启动；curl 201/409/403/404 可复现 |
| 14:00–16:00 | 周裔：Service 单测 + Controller 切片测试；孙宇萱准备复核清单 | 测试绿；证据表 |
| 16:00–17:00 | 孙宇萱 Review；周裔按意见整改 | PR Review 结论 |
| 17:00–17:30 | rebase/squash、更新 PR 描述、确认 CI | CI 绿、可合并 |
| 17:30–18:00 | 李昕彤合并门禁 | PR #85 合并，T4 解除阻塞 |

> 时间可按当天实际情况调整；若 12:00 仍编译不过，立即升级为阻塞并评估是否收缩到「只保 T4 所需的建题 + 激活」。

---

## 6. 完成标准（DoD）

- [ ] 仓库中不存在 `com.exam.*` 包；所有新增类在 `com.aiexam.modules.qbank.*`。
- [ ] `QuestionCreateReq` 有 package 声明；DTO 的 order/sortOrder 命名统一。
- [ ] `mvn -B verify` 本地通过；CI Backend / Frontend 均绿。
- [ ] 应用可在 dev/demo 启动；`POST /api/v1/questions` 返回 201，状态 `DRAFT`。
- [ ] AC-2 返回 409 `RUBRIC_DESCRIPTION_VAGUE`；AC-3 返回 409 `RUBRIC_SCORE_MISMATCH`；均为真实 Service 校验，不是 mock 抛异常。
- [ ] 激活接口返回 200，状态变为 `ACTIVE`；非本人 403，不存在 404，非法流转 409。
- [ ] 学生身份调用建题/改题返回 403。
- [ ] `QbankServiceImplTest` 覆盖：分值一致/不一致、禁用词、权限、锁题、部分更新、空 rubric。
- [ ] Controller 切片测试使用 `@MockitoBean` 与 `.requestAttr(AUTH_USER_ATTRIBUTE, user)`。
- [ ] PR 描述与实际代码一致，附测试证据（分支/commit/命令/输出/AC 对应）与 AI 使用说明。
- [ ] `docs/review/pr-85.md` 已写入；PR 页面 Review 结论为「通过 / 整改 / 阻塞」之一。
- [ ] 提交已 squash，信息符合 `type(scope): summary`。

---

## 7. 复现与验证命令

```bash
# 1. 编译与测试（不依赖 MySQL）
mvn -B verify

# 2. 启动（dev profile，需 DB 环境变量；具体以 docs/db-setup.md 为准）
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 3. 建题正常路径（示例，token 从登录获取）
curl -s -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:8080/api/v1/questions \
  -H "Authorization: Bearer $TEACHER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"type":"SHORT_ANSWER","stem":"题干","referenceAnswer":"参考答案","totalScore":10,"rubric":[{"description":"要点A","score":10,"order":1}]}'

# 4. 两类 409
#    - 评分点描述含「以及/等等/酌情/其他合理」
#    - 评分点分值之和 != totalScore
```

> 证据表建议列：分支、commit、运行人、日期、命令、结果、对应 AC。

---

## 8. 风险与回滚

| 风险 | 影响 | 应对 |
| --- | --- | --- |
| JPA 未获批，改走 JDBC | T3/T4 重写，T4 今晚检查点风险 | 10:00 前拍板；未决则按「只保建题 + 激活」收缩 |
| #80 未合并，pom/配置冲突 | T3 无法独立合并 | 基于 #80 分支联调，不提前合并；#80 合入后 rebase |
| JPA 与 P0 数据源配置冲突 | dev 启动失败 | 默认/test 排除 DataSourceAutoConfiguration，dev/demo 恢复；启动自检加入 DoD |
| 测试仍用 mock 自证 | AC 无真实证据 | 孙宇萱复核必须看到 Service 单测断言业务规则 |
| 时间不够 | T4 阻塞 | 立即收缩范围，锁题/查询后置，先合建题 + 激活 |

回滚：PR 未合并前直接关闭/继续整改；合并后如需回滚，使用 `git revert <merge-commit>`，不影响 spec/ADR 文档。

---

## 9. 变更记录

| 版本 | 日期 | 修改人 | 说明 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-05 | 李昕彤 | 建立 PR #85 整改清单、持久层决策、结对安排与 DoD |
