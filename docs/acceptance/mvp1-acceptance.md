# 第 6 组 MVP1 验收记录（AI 智能考试系统）

> 依据教师第 11 周模板。第 6 节只能验收人填写并署名，被验收方不可自填「通过」。
> 第 3/4/5 节由验收方记录人当场填写；课后补记视为证据丢失。

## 1. 基本信息【验收前：被验收方填基本信息；验收中：验收方补全角色】

- 组别：第 6 组（AI 智能考试系统 MVP1）
- 验收日期：2026-12-09（周三）
- 演示人（被验收方）：李昕彤（总协调 / 环境与资料说明）；周裔（T3/T4 进展）；钱斓轩（T5–T7 进展）；王麒博（grading 与 AI 复盘）；左恩东（spec 复盘）；孙宇萱（测试证据与复现）
- 验收人（验收方）：Sapphire-621
- 记录人（验收方）：aizixidexuefen
- 验收组成员（验收方 GitHub 账号）：aizixidexuefen（记录人）、Sapphire-621（验收人）
- 被验收方承接人：李昕彤（组长 / 联络人）
- 验收结论责任人：Sapphire-621（验收人署名）

## 2. 演示环境自检【被验收方提供，验收方核实】

- [x] 依赖已安装（JDK 21、Maven 3.9.9、Spring Boot 4.1.3）
- [x] 数据库已初始化（Docker Compose MySQL 8，宿主 3307；启动时执行 schema + seed）
- [x] 端口无冲突（应用 8080；数据库 3307）
- [x] 演示数据已预置（`seed-full.sql`：2 题、4 评分点、1 张 PUBLISHED 试卷、2 个试卷题）
- [x] 回滚方式：`docker compose down -v && docker compose up -d` 重置数据；`git reset --hard demo-tag` 回退代码；重启应用
- 自检结果：P0 + T2 演示无阻塞（登录、JWT 鉴权已实测通过）；T3/T4/T6 已在 12 月 9 日 main（6f544b0）由第六组自测返回 404，问题记录见演示脚本第 5 节；T5/T7 与 grading（T8–T12）本次不作必达项，未验证项按演示脚本如实标记
- 阻塞现象与日志：P0 + T2 演示路径无阻塞；T3/T4/T6 的 404 已复现并登记，不计入本次演示必达范围（截至 2026-12-10）
- 步骤 0 核验方式（按部署方式区分，供演示机执行）：① 数据库就绪——容器部署看 `docker compose ps` 中 mysql 为 healthy；本机 MySQL 看 3307 连接成功及预置数据查询结果；② 两种部署方式均核对 8080 启动日志（`Tomcat started on port 8080`）与 schema/seed 执行日志。命令见演示脚本第 1.1 节

## 3. 演示脚本执行记录【验收方记录人填写，记录预期/实际/证据】

> 本期演示口径（第 11 周轻量演示方案）：**本次展示范围**为已合并的 P0 + T2（步骤 1–2），优先展示；步骤 3–7（T3–T7）由各模块负责人按实际进展选讲；步骤 8（grading）可选，不作为本次必达项。**MVP1 功能范围未调整**，仍为 T1–T12（见 `plans/mvp1-plan.md` 第 2 节、`spec/mvp1-scope.md` 第 2 节），本表不将未演示项写作「砍掉」。未完成 / 未验证项如实记录，不临时赶工。
>
> 已与第 7 组记录人统一表述（#99 第 7 节）：T3–T7 属**本次展示范围之外**，**MVP1 功能范围未调整**，不写作「砍掉」。证据来源区分：T3/T4/T6 保留**第六组 12 月 9 日自测结果**（404，见第 2 节与演示脚本第 5 节）；其余未演示项目记「未验证」，其中第 7 组未现场核验的项目注明「**验收方未现场验证**」。若后续正式调整 MVP1 范围，须附决策依据并先改 `plans/mvp1-plan.md` / `spec/mvp1-scope.md`，再同步两份验收材料。

| 步骤 | 预期 | 实际 | 证据（截图/日志/响应） | 结论 |
| --- | --- | --- | --- | --- |
| 0 环境自检 | 按部署方式核验数据库就绪：容器部署看 mysql healthy；本机 MySQL 看 3307 连接与预置数据查询；两种方式均核对 8080 启动与 schema/seed 日志（方式见第 2 节） |  |  |  |
| 1 教师登录 | 200；返回 JWT 与 `role=TEACHER` |  |  |  |
| 2 无 token / 越权 | 401 `UNAUTHORIZED`；403 `FORBIDDEN` |  |  |  |
| 3 建题（正常/模糊词/分值不符） | 201；409 `RUBRIC_DESCRIPTION_VAGUE`；409 `RUBRIC_SCORE_MISMATCH` |  |  |  |
| 4 组卷 DRAFT | 200；总分=各题汇总；快照字段完整 |  |  |  |
| 5 发布（正常/空卷/总分不符/窗口非法） | 200；409 `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` |  |  |  |
| 6 进入/重复进入/窗口外/草稿 | 200；重复返回同一 `answerSheetId`；403 `EXAM_NOT_STARTED` / `EXAM_CLOSED`；草稿 200 |  |  |  |
| 7 交卷/重复交卷/交卷后保存 | 200 `SUBMITTED`；409 `EXAM_ALREADY_SUBMITTED`；保存草稿 409 |  |  |  |
| 8 grading（可选） | 按 module-03 AC |  |  |  |

## 4. AC 验收表【验收方填写并下结论】

> 无证据不通过；AC 歧义记入 `spec-badpoints.md`。未演示的 AC 记「未验证」；第 7 组未现场核验的项目同时注明「验收方未现场验证」，与第六组自测结果分开记录。

### module-01 qbank

| AC | 预期 | 实际/证据 | 结论 |
| --- | --- | --- | --- |
| AC-1 建题与状态 | 保存成功；默认 `DRAFT`，可转 `ACTIVE` 供组卷 |  |  |
| AC-2 模糊评分点 | 409 `RUBRIC_DESCRIPTION_VAGUE` |  |  |
| AC-3 分值不匹配 | 409 `RUBRIC_SCORE_MISMATCH` |  |  |
| AC-4 组卷草稿 | `DRAFT`；总分=各题之和；单题分值继承不可改 |  |  |

### module-02 exam

| AC | 预期 | 实际/证据 | 结论 |
| --- | --- | --- | --- |
| AC-1 发布考试 | `PUBLISHED`；`publishedAt` 为服务端时间 |  |  |
| AC-2 首次/重复进入 | 首次建 `DRAFT` 答卷；重复返回同一份 |  |  |
| AC-3 草稿保存与续答 | 内容回显；`savedAt` 为服务端时间 |  |  |
| AC-4 手动交卷 | `SUBMITTED`；`submitType=MANUAL`；只读 |  |  |
| AC-5 到点自动交卷 | `SUBMITTED`；`submitType=AUTO`；`submittedAt=endAt` |  |  |
| AC-6 重复交卷 | 409 `EXAM_ALREADY_SUBMITTED`；内容不变 |  |  |
| AC-7 窗口外操作 | 403 `EXAM_NOT_STARTED` / `EXAM_CLOSED` |  |  |
| AC-8 发布校验 | 409 `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` |  |  |
| AC-9 越权与不存在 | 403 `FORBIDDEN`；404 `ANSWER_SHEET_NOT_FOUND` |  |  |
| AC-10 自动保存失败可恢复 | 1s/2s/4s 重试 3 次；显示「未保存」；恢复后清除 |  |  |
| AC-11 交卷不丢答案 | 交卷事务保存全部答案；失败保持 `DRAFT` |  |  |

### module-03 grading（本周不作为演示必达项；未实现则整表记「未验证」）

| AC | 预期 | 实际/证据 | 结论 |
| --- | --- | --- | --- |
| AC-1 已交卷才可初评 | 仅 `SUBMITTED` 可初评；草稿 409 `ANSWER_NOT_SUBMITTED` |  |  |
| AC-2 正常逐点评分 | `SUCCEEDED`；保存逐点命中、`aiScore` 与理由 |  |  |
| AC-3 成功结果复用 | 不重复调用模型、不新增 GradeResult |  |  |
| AC-4 输出结构与二值校验 | 整体拒绝并 `FAILED`；502 `AI_OUTPUT_INVALID` / `AI_SCORE_OUT_OF_RANGE` |  |  |
| AC-5 模型异常 | `FAILED`；502 `AI_SERVICE_TIMEOUT` / `AI_SERVICE_UNAVAILABLE`；不记 0 分 |  |  |
| AC-6 人工降级 | 保存 `reviewedScore`；不伪造 `aiScore` |  |  |
| AC-7 采纳与修改留痕 | 保留 `aiScore`；记录复核人与时间；发布后锁定 |  |  |
| AC-8 确认分边界 | 0/满分有效；越界 400 `INVALID_REVIEWED_SCORE` |  |  |
| AC-9 未满足发布条件 | 409 `PAPER_NOT_CLOSED` / `NO_SUBMITTED_ANSWER_SHEETS` / `GRADE_NOT_FULLY_REVIEWED` |  |  |
| AC-10 整场统一发布 | 全复核后发布；`finalScore` 为确认分汇总 |  |  |
| AC-11 发布前后可见性 | 未发布 403 `SCORE_NOT_PUBLISHED`；发布后仅本人可见 |  |  |
| AC-12 访问隔离 | 403 `FORBIDDEN`；401 `UNAUTHORIZED`；404 `ANSWER_SHEET_NOT_FOUND` |  |  |
| AC-13 重复与迟到请求 | 每题唯一 GradeResult；迟到结果 409 `AI_RESULT_DISCARDED`；重复发布 200 原记录 |  |  |
| AC-14 空答案 | 纳入待复核；可人工确认 0 分；不自动视为已复核 |  |  |

## 5. PR 闭环检查【验收方填写】

> 验收方查 GitHub PR 页面，不靠口述；五项缺任一标「整改」。
> 以验收当天 `main` 上已合并 PR 为准；T3 建题 / 评分点 PR #85 等进展中 PR 若未合并，记「开发中」，不计入本次闭环通过。

| PR | 关联 Issue/spec | 测试证据 | Agent 评审 | 人工裁决 | 整改复查 | 结论 |
| --- | --- | --- | --- | --- | --- | --- |
| #75 T2 登录/JWT | #42；module-02 AC-9；contract §5 | `AuthIT` 6 项通过；PR 记录 | 待验收方核查 | 待验收方核查 | 待验收方核查 |  |
| #80 P0 地基 | #79；ADR-002；contract §2.4/2.5；G-06 | `mvn verify` + MySQL 8 实测 | 待验收方核查 | 待验收方核查 | 待验收方核查 |  |
| #71 T1 建表 | #39；ADR-001 | 待验收方核查 | 待验收方核查 | 待验收方核查 | 待验收方核查 |  |
| #74 CI workflow | #67 | 待验收方核查 | 待验收方核查 | 待验收方核查 | 待验收方核查 |  |

## 6. 验收结论【验收人填写并署名，被验收方不可自填】

- 结论：待验收人填写（通过 / 整改 / 阻塞）
- 理由：
- 验收人署名：____________
- 日期：____________

## 7. 补丁清单【验收方提出补丁项与优先级，被验收方确认负责人与计划】

> 完整清单（含计划完成与复查记录）见 `docs/acceptance/mvp1-patch-list.md`，本节记录验收方现场提出的补丁项。

| 序号 | 补丁项 | 优先级(验收方建议) | 负责人(被验收方认领) | 验收标准(怎么算修好) | 复查结果 |
| --- | --- | --- | --- | --- | --- |
| 1 | T3–T7 未验证 AC（演示步骤 3–7）：本次展示范围之外，MVP1 范围未调整 | P1 | 周裔 / 钱斓轩 | 对应 AC 的 curl、状态码、响应体齐全并通过 | 待复查 |
| 2 | 7 条 AI 幻觉候选写入 CLAUDE.md 黑名单 | P1 | 李昕彤 | CLAUDE.md 出现黑名单段落且覆盖 7 条对应规则 | 待复查 |
