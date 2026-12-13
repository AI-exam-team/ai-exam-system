# 第 6 组 spec 坏点清单（AI 智能考试系统）

> 依据教师第 11 周模板。本文件记录需求文档问题（歧义 / 缺失 / 矛盾），不是代码 bug。
> 由被验收方提供初稿，验收方核实是否已回写。
> 本期分工：左恩东整理已有 spec 问题初稿，孙宇萱核对相关测试证据与复现条件，李昕彤复核回写状态。

## 1. 坏点列表

| 序号 | 原表述 | 问题类型（歧义/缺失/矛盾） | 影响 AC | 建议修改 | 是否已回写 | 回写文件 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | `module-02 AC-10/AC-11` 描述前端 1s/2s/4s 重试与「交卷不丢答案」的页面行为 | 缺失：纯后端验收无法观测重试时序与页面状态，AC 可测性不足 | AC-10、AC-11 | 拆分为后端可验证 AC（保存幂等、交卷事务）与前端 AC；或明确验收方式 | 否 | 待回写 `spec/module-02-exam.md` |
| 2 | `module-03` 原文："成绩逻辑状态…其存储表达由后续契约 / 设计明确" | 缺失：未定义成绩发布状态的存储方式 | AC-9、AC-10 | 明确 `GradePublication` 唯一记录，READY 由数据推导，不建独立成绩表 | 是 | `spec/module-03-grading.md` G-06、`spec/contract-v0.3.md` |
| 3 | `module-02 AC-5`："服务端执行自动交卷"，未说明触发方式 | 缺失：定时扫描与请求兜底的实现边界未定 | AC-5 | 明确采用定时扫描 + 请求兜底，条件更新保证幂等 | 部分回写（ADR 决策） | `adr/ADR-002-exam-submit-idempotency.md`、`docs/spike/spike-auto-submit-trigger/README.md` |
| 4 | `module-03 AC-4/AC-5` 同时可能出现 `AI_OUTPUT_INVALID`、`AI_SCORE_OUT_OF_RANGE`、`AI_SERVICE_TIMEOUT` | 歧义：多个错误码的优先级未写清 | AC-4、AC-5 | 明确「可解析数值越界优先 `AI_SCORE_OUT_OF_RANGE`，其余结构/一致性错误 `AI_OUTPUT_INVALID`」 | 是 | `spec/contract-v0.3.md` G-03、`spec/openapi.yaml` |
| 5 | `contract-v0.1 §1` 明确"契约不规定数据库表结构"，但 T1/T6 需要落地 DDL | 缺失：DDL 的归属与版本未指定，易各自建表 | T1、T6、T7 | 指定 `docs/database/schema.sql` 为唯一定义，变更需评审 | 部分回写 | `docs/database/schema.sql`、`docs/db-setup.md` |

## 2. 无坏点说明（如无）

- 核查方式：对照 `spec/module-01~03`、`spec/contract-v0.1/v0.3`、`spec/openapi.yaml` 与第 9–10 周评审记录；孙宇萱复核相关测试证据。
- 为什么 spec 足够清楚：不适用（上表已列 5 条）。

## 3. 验收方核实记录（2026-12-09，记录人：刘艺彤）

- 第 1 条（AC-10/11 可测性）：**未回写属实**——spec/module-02-exam.md L73/78 及 L115-118 仍为前端行为描述，未拆分后端可验证 AC。建议进补丁清单（已对应 `mvp1-patch-list.md` 第 4 项）。
- 第 2 条（成绩状态存储）：**回写属实**——module-03-grading.md L162 G-06 已冻结 GradePublication 唯一记录决策。
- 第 3 条（自动交卷触发）：**部分回写属实**——ADR-002 与 docs/spike/spike-auto-submit-trigger/README.md 均存在。
- 第 4 条（AI 错误码优先级）：**回写属实**——contract-v0.3.md L24 明确「越界检查优先于一致性检查」，L100 错误码表在列。
- 第 5 条（DDL 归属）：**部分回写属实**——docs/database/schema.sql、seed-*.sql、users.sql 均存在。
- 核实方式：逐条打开引用文件比对（只读副本 + GitHub 页面）。
