# CLAUDE.md — AI 协作入口

**本文件只做入口，细则以 `agent-rules.md` 为准。** 请勿在本文件重复维护规则；规则变更只改 `agent-rules.md`。

## 项目一句话

面向高校课程的主观题考试系统：教师建题组卷并发布考试，学生在线作答，DeepSeek 完成主观题初评，教师复核定分。

## 每次会话必读（按顺序）

1. `context.md` — 业务、角色、实体、技术栈、范围边界
2. `agent-rules.md` — AI 开发契约（强制）
3. `spec/README.md` → `spec/spec-v0.1.md` → 相关模块 spec / ADR

## 本周红线（第 10 周）

- 第 10 周只解锁 T1、T2 任务：可在各自任务分支实现 `src/`、`tests/`；其余任务未解锁前不得提前开发。
- 探针验证代码仍只允许放在 `docs/spike/`，且须遵守 `docs/spike/README.md`。
- 禁止修改他人模块；跨模块改动先改 spec/ADR。
- 禁止硬编码密钥、API Key、口令；不提交 `.env`。
- 不直接提交 `main`；一律通过 PR 合并。

## 关键 Non-Goals（不得扩展）

- 不做客观题与自动判分
- 不做管理员角色、自助注册、密码找回、支付、排名、监考
- 不做 AI 出题、错题讲解、自动定分
- 不做多租户、移动端、第二家模型接入

## AI 幻觉黑名单（第 11 周补丁 #7 / 第 13 周落地）

> 来源：`docs/acceptance/ai-hallucination-log.md` 第 1~7 条；对应 `AI-01~AI-07`。以下为强制禁止项，违反即视为阻塞项。

- **AI-01** 禁止凭旧版包名导入 Boot 类。按 pom 解析实际依赖，在 Boot 4 JAR 核对 `org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration` 并编译验证。
- **AI-02** 禁止假设默认 JDBC 不影响测试启动。无 MySQL 跑默认 `AuthIT`，另查 dev/demo 连接日志，分开记录。
- **AI-03** 禁止依赖 MySQL 默认排序规则。库、表显式使用 `utf8mb4_0900_ai_ci`，核对外键两端字符列，新库连跑两次 schema 无 3780。
- **AI-04** 禁止假定命令行导入中文自动使用 UTF-8。两份 seed 显式 `SET NAMES utf8mb4`，分别经标准输入导入并比对中文；完整样本核对 2 题、4 评分点、1 卷、2 试卷题。
- **AI-05** 禁止猜测 Windows 安装器参数。按实际版本核对帮助或官方说明，记录退出码和服务状态，失败不得报成功。
- **AI-06** 禁止假设 `gh` 已安装或已授权。先查命令和账号，缺失时用已授权网页或 API 核对仓库与 PR，证据不得含凭证。
- **AI-07** 禁止假定 Maven 在 PATH 或本地与 CI 环境相同。分别核对 Java、Maven 版本和入口，记录工作目录、命令、测试数和构建结论，缺失时明确说明。

**AI-08（补丁 #7 追溯检查）**：合并后按幻觉记录序号 → `CLAUDE.md` 对应段落 → 合并提交 → 复查结论逐条核验，再更新覆盖数。历史记录：2026-12-09 验收核实 0/7 条进入黑名单；第 13 周本段落落地 7/7 条，保留 0/7 历史记录，合并后由组长更新覆盖数。

## 分支与 PR

- 一任务一分支，从 `main` 拉出：`feature/issue-<issue>-<short-name>` 或 `docs/issue-<issue>-<short-name>`。
- 提交信息：`type(scope): summary`。
- PR 必须关联 Issue、关联 spec、填写 AI 使用说明、测试证据、风险与回滚。
- 至少 1 名非作者模块 owner 评审；契约文件 PR 须集成负责人评审。

## 技术栈（不得擅自引入其他依赖）

Vue 3 · Java 21 / Spring Boot 4.1 · MySQL 8 · DeepSeek · JWT · Docker

## 遇到不确定

停止并在 Issue/PR 中列出待确认项，升级给集成负责人；不要自行补全业务规则。
