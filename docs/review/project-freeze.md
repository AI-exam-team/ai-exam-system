# 项目冻结记录（project-freeze）

| 项目 | 内容 |
| --- | --- |
| 版本 | v1.0（最小冻结包） |
| 日期 | 2026-12-31 |
| 负责人 | 组长（集成与契约） |
| 依据 | 课程第 15 周检查表、`docs/review/mvp2-integration-regression.md`、`docs/review/defense-package-checklist.md` |
| 关联 Issue | #108（第 14 周冲刺收口）；Issue 收口记录见第 6 节 |

---

## 1. 封版版本与范围

- 封版版本：`v1.0-freeze`
- **封版范围**：`main` 上已合并的 T1（建库建表）、T2（登录/JWT）、T3（建题、校验、激活、列表）、T13（迁移执行与回滚记录）、T14（qbank 内部端口四端口 + 单测）及对应契约/计划/评审文档。
- **未实现、不在本次封版范围**：T4 组卷（PR #87 已关闭未合并）、T15–T16（快照校验、发布）、T17–T19（进入、作答、交卷、自动交卷）、T20–T24（AI 初阅卷、复核、发布、查分）；无前端页面、无部署地址。
- **范围声明**：MVP2 全链路未打通，本封版为 MVP1 子集（T1–T3 + T13/T14）；T14 为进程内端口，无 HTTP 端点，不影响现场演示链路（登录 → 建题 → 激活）。演示范围与证据见 `docs/review/mvp2-integration-regression.md`。
- 演示数据：`docs/database/seed-qbank.sql`（2 题、4 评分点）。

## 2. Tag 与提交哈希

| 项 | 值 |
| --- | --- |
| Tag | `v1.0-freeze`（annotated，已推送远端） |
| 封版提交 | `f52e57806a4cdb998bd08305a6c1b78772e8e11c`（`git rev-parse v1.0-freeze^{commit}`） |
| 校验 | Tag 指向提交与封版时 `main` HEAD 一致（`git rev-parse HEAD` = `f52e578`）；本文件为打 Tag 后回填哈希的元数据提交 |

## 3. 冻结前必修判定

| 判定项 | 结论 | 依据 |
| --- | --- | --- |
| 阻塞演示 | 无：登录、鉴权、建题、两类 409、激活、重复激活 409、列表均已实测 | `mvp2-integration-regression.md` §3 |
| 核心 AC 失败 | 封版范围内 AC 均有 curl/DB 证据；未实现 AC 不在封版范围 | 同上 |
| 环境 / 迁移崩溃 | 无：`mvn test` 通过；V13 校验 SQL 可执行；`SHOW TABLES` 8 表可读 | W1 实跑记录 |
| 数据破坏 | 无：失败分支事务回滚，DB 行数不变 | 同上 |
| 严重并发 / 幂等缺陷 | 封版范围内无：激活为条件更新，重复激活 409 | 同上 |
| 未实现项 | 不属缺陷必修，单列于第 1 节封版范围 | 第 1 节 |

> 红线：未跑全链路不封版——本次如实记录“已实现链路集成 + 全量回归”，MVP2 全链路未打通，在第 1 节明示，不合并进已知问题清单。

## 4. 已知问题清单（仅 P2，不影响演示与核心 AC）

| 编号 | 现象 | 优先级 | 是否影响演示 | 负责人 | 计划处理 |
| --- | --- | --- | --- | --- | --- |
| K-1 | 无前端页面，仅后端 API（curl 演示） | P2 | 否 | 组长 | 后续迭代 |
| K-2 | 无部署地址，仅本地运行（纯后端 API） | P2 | 否 | 组长 | 后续迭代 |
| K-3 | 演示链路仅覆盖题库前半段（登录、建题、校验、激活、列表），组卷及之后链路未实现 | P2 | 否 | 各模块主笔 | 按 `plans/mvp2-plan.md` 关键路径 T14→T15/T16→T17→T18→T20… 推进 |
| K-4 | `docs/review/t13-migration-execution.md` 末尾 3 张回滚证据为 GitHub 外链图片，离线查看不便 | P2 | 否 | 组长 | 后续归档到 `docs/review/assets/` |
| K-5 | 历史 PR 描述与最终 diff 存在表述差异（如 #112 曾提及 `pom.xml`），以评审记录与最终 diff 为准 | P2 | 否 | 组长 | 已在 PR 评论与评审记录说明，不再追溯改写 |

## 5. 冻结后变更审批规则

- 仅 P0 问题可申请冻结后变更；未审批不得修改 `main` 或 `v1.0-freeze` Tag。
- 每条申请记录：申请人 / 批准人 / 原因 / 影响 AC / 回归证据 / 是否重打 Tag。
- 批准人：组长（集成与契约）；涉及契约或跨模块时须集成负责人确认。

| 日期 | 申请人 | 批准人 | 原因 | 影响 AC | 回归证据 | 是否重打 Tag |
| --- | --- | --- | --- | --- | --- | --- |
| — | — | — | — | — | — | — |

## 6. Issue 收口记录（2026-12-31）

### 6.1 已完成并关闭（6 个）

| Issue | 标题 | 关闭依据 | 状态 |
| --- | --- | --- | --- |
| #82 | docs(acceptance): spec 坏点复盘初稿（≥3 条） | `docs/acceptance/spec-badpoints.md` 归档 5 条（第 7 组核实见第 3 节），PR #86/#101 合入；坏点已拆为 `spec/mvp2-scope.md` §4/§5 增量 AC | closed（completed） |
| #83 | docs(acceptance): AI 幻觉复盘初稿与黑名单（≥5 条） | `docs/acceptance/ai-hallucination-log.md` 7 条归档（PR #86/#101）；7 条规则写入 `CLAUDE.md` 黑名单 AI-01~AI-08（PR #107），`spec/mvp2-scope.md` §8.2 回写 | closed（completed） |
| #84 | chore(acceptance): 第 11 周两条验收线执行与记录 | `mvp1-acceptance.md`、`mvp1-demo-script.md`、`mvp1-patch-list.md`、`spec-badpoints.md`、`ai-hallucination-log.md` 归档（PR #86/#101）；第 5 组验收预检见 `docs/acceptance/group5-precheck/` | closed（completed） |
| #103 | 资产沉淀：spec 坏点回写与 AI 幻觉黑名单 | `CLAUDE.md` AI-01~AI-08（含 AI-08 追溯检查）、`spec/mvp2-scope.md` §8.2；残留 `spec/module-02-exam.md` 原文同步随 T5–T7 顺延（#43–#45） | closed（completed） |
| #104 | 第 11 周验收整改：补丁 #1–#7 修复与复查 | 可完成项已落地：#7 黑名单、#3 qbank 接口签名冻结并实现 T14（PR #112）、#2/#4 文档级说明、#1 中 T3（PR #102）；未完成的 T4、T5–T7、T8–T12 转入 #43–#50 跟踪并在第 1 节登记；第 7 组复查结论以 `mvp1-patch-list.md` 第 2 节为准 | closed（completed） |
| #108 | 第十四周 MVP2 开发冲刺与跨模块协作（从轻版） | T13（PR #111）、T14（PR #112）、上下文规则与跨模块初检（PR #113）已合入；回归证据见 `docs/review/mvp2-regression-evidence.md`（PR #115），摘要并入 `mvp2-integration-regression.md`；T15–T24 顺延 | closed（completed） |

### 6.2 未实现、保留 open 并标注 `deferred`（8 个）

处理方式：每个 issue 追加统一评论（本轮封版未实现、登记于本文件第 1 节封版范围说明、列出对应 AC），并新增仓库标签 `deferred` 标注。

| Issue | 任务 | 对应 AC |
| --- | --- | --- |
| #43 | T5 发布考试与时间窗口校验 | `module-02 AC-1/AC-7/AC-8`、`mvp2-scope AC-E1` |
| #44 | T6 进入考试与草稿保存 | `module-02 AC-2/AC-3/AC-10`、`mvp2-scope AC-E2` |
| #45 | T7 交卷与幂等控制 | `module-02 AC-4/AC-5/AC-6`、`mvp2-scope AC-E3/AC-E4` |
| #46 | T8 AI 初评与结果复用 | `module-03 AC-1/AC-2/AC-3`、`mvp2-scope AC-G1` |
| #47 | T9 AI 输出校验与失败降级 | `module-03 AC-4/AC-5`、`mvp2-scope AC-G2` |
| #48 | T10 教师逐题复核与留痕 | `module-03 AC-6/AC-7/AC-8`、`mvp2-scope AC-G3` |
| #49 | T11 整场复核校验与成绩发布 | `module-03 AC-9/AC-10`、`mvp2-scope AC-G4` |
| #50 | T12 学生查分与访问隔离 | `module-03 AC-11/AC-12`、`mvp2-scope AC-G5` |

### 6.3 收口结果

- open issue：14 → 8（仅保留上述 8 个顺延任务，均带 `deferred` 标签）。
- open PR：0（契约 PR #114、T14 PR #112、回归证据 PR #115、封版冻结包 PR #116 已合并，`main` 最新 `f52e578`，即 `v1.0-freeze` 指向提交）。
- 新增标签：`deferred`（本轮封版未实现，已登记封版范围说明，后续迭代处理）。
