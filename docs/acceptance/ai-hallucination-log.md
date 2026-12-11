# 第 6 组 AI 幻觉清单（AI 智能考试系统）

> 依据教师第 11 周模板。记录 Agent 生成的不存在 API / 依赖 / 字段 / 方法，或对环境的错误假设。
> 由被验收方提供初稿，验收方核实是否已修复、是否进入黑名单。
> 本期分工：王麒博整理已有 AI 幻觉记录，孙宇萱核对测试证据，李昕彤复核是否加入 CLAUDE.md 黑名单。

## 1. 幻觉列表

| 序号 | 现象 | 影响文件 | 处理方式 | 是否已修复 | 是否加入 CLAUDE.md 黑名单 |
| --- | --- | --- | --- | --- | --- |
| 1 | 使用 Spring Boot 3 的包路径 `org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration`，Boot 4.1.3 中不存在 | `src/main/java/com/aiexam/AiExamApplication.java` | 改为 `org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration`，以 jar 实际包名为准 | 是 | 否（候选：Boot 4 包路径必须先在依赖 jar 中核实） |
| 2 | 引入 `spring-boot-starter-jdbc` 后假设测试无需数据库即可启动，实际自动装配 DataSource 导致 `AuthIT` 上下文失败 | `pom.xml`、`AiExamApplication.java`、`application.yml` | 默认 profile 排除 `DataSourceAutoConfiguration`，仅 dev/demo 手动装配 | 是 | 否（候选：新增数据源依赖必须同时验证无库启动） |
| 3 | 生成 DDL 时显式写 `utf8mb4_unicode_ci`，与数据库既有排序规则 `utf8mb4_0900_ai_ci` 不一致，外键报 3780 | `docs/database/schema.sql` | 建库与建表统一显式指定 `COLLATE utf8mb4_0900_ai_ci`（第 4、21 行），与既有表排序规则一致 | 是 | 否（候选：建表排序规则必须与既有表一致） |
| 4 | seed 脚本未声明 `SET NAMES utf8mb4`，通过 stdin 执行时中文写入报 `Data too long for column 'title'` | `docs/database/seed-qbank.sql`、`seed-full.sql` | 脚本开头增加 `SET NAMES utf8mb4;` | 是 | 否（候选：含中文的 SQL 脚本必须显式声明字符集） |
| 5 | 假设 Docker Desktop 安装器支持 `--installation-dir=D:\Docker`，实际退出码 -5，未安装成功 | Docker 安装流程（本机环境） | 改用默认安装 + 目录联接 `C:\Program Files\Docker → D:\Docker\Docker`，WSL 数据放 `D:\Docker\wsl` | 是 | 否（候选：不要假设 Windows 安装器支持自定义目录） |
| 6 | 假设 Windows 环境存在 `gh` CLI，执行 `gh pr list` 失败（command not found） | 协作流程（非仓库代码） | 改用 GitHub REST API + 本地 Git 凭据 | 是 | 否（候选：工具链能力先探测再使用） |
| 7 | 假设本机已安装 Maven，实际 `mvn` 不在 PATH | 构建流程（非仓库代码） | 临时下载 Maven 3.9.9 验证；CI 使用 GitHub Actions 内置环境 | 是 | 否（候选：构建命令先在 CI 与本地探测） |

## 2. 无幻觉说明（如无）

- 核查方式：对照编译错误、`mvn -B verify`、MySQL 8 实测、Docker 实际安装结果逐项复核；孙宇萱复核测试证据。
- 为什么无：不适用（上表已列 7 条）。

## 3. 验收方核实记录（2026-12-09，记录人：刘艺彤）

- 修复核实：7 条幻觉的处理方式与影响文件逐条比对仓库现状，修复声明与代码/文档现状一致（包路径已改 Boot 4、DataSource 排除已配置、seed 脚本含 SET NAMES utf8mb4）。
- 排序规则更正（2026-12-11，依据复审核查）：第 3 条原写「schema 无显式 COLLATE」与仓库现状不符。`docs/database/schema.sql` 第 4 行建库、第 21 行建表均显式指定 `utf8mb4_0900_ai_ci`；第 3 条已按实际改为「显式统一为 `utf8mb4_0900_ai_ci`」。保留原记录人与日期，请记录人刘艺彤确认此更正。
- 黑名单核实：**0 条进入黑名单**——CLAUDE.md 与 agent-rules.md 中均无黑名单段落，「候选」状态未落地；已作为 P1 补丁项列入 `mvp1-patch-list.md` 第 7 项。
