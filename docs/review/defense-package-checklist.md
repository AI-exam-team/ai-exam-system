# 答辩材料包与过程制品自查清单（defense-package-checklist）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.1（第 15 周封版稿） |
| 日期 | 2027-01-02 |
| 负责人 | 组长（集成与契约） |
| 依据 | 课程期末答辩要求、`docs/review/project-freeze.md`、`docs/review/mvp2-integration-regression.md` |

---

## 1. 答辩材料包清单（PBL 提交）

| 编号 | 材料 | 负责人 | 状态 | 入口/说明 |
| --- | --- | --- | --- | --- |
| 1 | 3 分钟无剪辑演示录屏 | 周裔（操作录制）＋钱斓轩（口径核对） | 待完成 | 已实现链路实跑（含失败分支、DB 证据）→ V13 校验 → 未实现如实标注；网盘链接开放至课程结束 |
| 2 | 答辩 PPT 定稿 | 王麒博（主笔）＋左恩东（核对）＋组长（架构/封版页） | 待完成 | 10 分钟结构；含封版 Tag、已知问题清单、冻结后变更审批规则；不堆功能截图 |
| 3 | 小组考核存档资料（PBL 标准封面） | 王麒博（填写）＋全体（学号、贡献度）＋组长（终审） | 待完成 | 使用 `26项目文档模板.docx`；贡献度如实填写、合计 100%；纸质版第 16 周课堂提交 |
| 4 | 其他辅助资料 | 左恩东 | 待完成 | 合并为一份 PDF：`ai-hallucination-log.md`、`spec-badpoints.md`、`t13-migration-execution.md`、`pr-mvp2-crossmodule.md`、测试证据 |

## 2. 过程制品自查：PR → Issue → AC → 证据

| PR | Issue / 任务 | 对应 AC | 证据 |
| --- | --- | --- | --- |
| #71 | #39 / T1 | `module-01 AC-1/AC-3/AC-4` | `docs/database/schema.sql`、`docs/review/pr-71.md` |
| #74 | — | CI 构建与测试 | `.github/workflows/`、`docs/review/pr-74.md` |
| #75 | #42 / T2 | `module-02 AC-9` | `AuthIT`、PR #75 测试证据 |
| #80 | #79 / P0 | JDBC/MySQL 地基 | 数据源接入与答卷评分表补齐（PR #80） |
| #102 | #40 / T3 | `module-01 AC-1/AC-2/AC-3` | `QuestionServiceTest`、`QuestionControllerTest` |
| #111 | #109 / T13 | `mvp2-scope AC-B1/AC-B3` | `docs/review/t13-migration-execution.md` |
| #112 | #110 / T14 | `mvp2-scope AC-B3` | `PaperLifecycleServiceTest`（16 项） |
| #113 | #108 / 第 14 周 | 协作规则与跨模块初检 | `docs/review/mvp2-context-rules.md`、`docs/review/pr-mvp2-crossmodule.md` |
| #114 | #110 / 契约 | 错误码登记 | `spec/mvp2-scope.md`（`PAPER_NOT_PUBLISHED` 候选码） |
| #115 | #108 / 回归证据 | `mvp2-scope AC-B1/AC-B3` | `docs/review/mvp2-regression-evidence.md`（T13 8 项 + T14 16 项） |

## 3. 资产回写与使用追踪

### 3.1 spec 坏点（5 条，来源 `docs/acceptance/spec-badpoints.md`）

| 坏点 | 回写位置 | 使用情况 |
| --- | --- | --- |
| #1 `module-02 AC-10/AC-11` 可测性 | `spec/mvp2-scope.md` §4 AC-E4（拆为可测自动交卷与提交兜底） | 已进入 T19 验收口径；`module-02` 原文同步随 T6–T7 顺延（#44–#45） |
| #2 契约字段歧义 | `spec/contract-v0.3.md` 冻结登记（`AC-G2`） | 已用于 grading 契约评审 |
| #3 `AC-5` 自动交卷触发方式 | `spec/mvp2-scope.md` §4 AC-E4（`fixedDelay=30s`、单批 200、`submittedAt=endAt`） | 已进入 T19 验收口径 |
| #4 复核/成绩边界 | `spec/contract-v0.3.md` 冻结登记（`AC-G4`） | 已用于 grading 契约评审 |
| #5 DDL 归属 | `docs/architecture/mvp2-migration-plan.md` M-1 / T13 | 已在 T13 迁移记录中执行核对 |

### 3.2 AI 幻觉（7 条，来源 `docs/acceptance/ai-hallucination-log.md`）

| 规则 | 回写位置 | 使用情况 |
| --- | --- | --- |
| AI-01 Boot 4 包路径 | `CLAUDE.md` 黑名单 | 编译验证 `org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration` |
| AI-02 默认 JDBC 不影响测试启动 | `CLAUDE.md` 黑名单 | 默认/test profile 排除 JPA；`AuthIT` 单独记录（无 MySQL 不跑默认 `AuthIT`） |
| AI-03 MySQL 排序规则 | `CLAUDE.md` 黑名单 | 库表显式 `utf8mb4_0900_ai_ci`，新库连跑两次 schema 无 3780 |
| AI-04 命令行导入中文编码 | `CLAUDE.md` 黑名单 | 两份 seed 显式 `SET NAMES utf8mb4`，导入后比对中文 |
| AI-05 Windows 安装器参数 | `CLAUDE.md` 黑名单 | 记录退出码与服务状态，失败不报成功 |
| AI-06 `gh` 未安装/未授权 | `CLAUDE.md` 黑名单 | 用已授权 API/网页核对仓库与 PR，证据不含凭证 |
| AI-07 Maven/JDK 环境差异 | `CLAUDE.md` 黑名单 | 记录 JDK 21、Maven 入口、工作目录与测试数（Python/LSP 环境一致） |
| AI-08 追溯检查 | `CLAUDE.md` 黑名单 | 第 13 周落地 7/7 条并保留 0/7 历史记录；`spec/mvp2-scope.md` §8.2 转为增量 AC 与证据方式 |

## 4. 冻结包文档清单

| 文档 | 说明 |
| --- | --- |
| `docs/review/project-freeze.md` | 封版范围、Tag 与哈希、冻结前必修判定、已知问题清单、变更审批规则、Issue 收口记录 |
| `docs/review/mvp2-integration-regression.md` | 集成链路步骤表、全量回归结果、失败定位与结论（未实现清单） |
| `docs/review/defense-package-checklist.md` | 本文件 |
| `docs/review/defense-rehearsal-feedback.md` | 彩排反馈骨架（彩排后回填） |
| `docs/review/mvp2-regression-evidence.md` | 第 14 周回归证据（PR #115） |

> 说明：本清单仅记录仓库内可核对的事实；未完成的材料标注“待完成”，不写成已通过。
