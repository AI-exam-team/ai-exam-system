# GitHub Projects 看板使用说明

> 状态：2026-12-03 更新，对应当前 Project #2 的实际配置。
> 看板：<https://github.com/orgs/AI-exam-team/projects/2>
> 看板是**进度唯一依据**；微信群只做提醒和讨论，群里说“看过了”“做完了”不作为状态或评审依据。

## 一、5 分钟上手

1. 打开 Project #2，默认看到 `本轮看板`。
2. 找自己的卡：点 `我的任务` 视图（自动筛选 `assignee:@me`）。
3. 开始干活：把卡片拖到 **In Progress**。
4. 提交 PR：先绑定 Issue（PR 首行 `Closes #编号`），再把卡片拖到 **Review**，并在 `Review assignment` 写评审人。
5. 被卡住：拖到 **Blocked**，在 `Dependency reference` 写被什么卡住。
6. PR 合并后：卡片会自动变 **Done**；没变就手动拖，并确认卡片确实关联了 PR。
7. 新任务：先建 Issue，工作流会自动加入看板并置为 **Todo**。

---

## 二、状态（Status）与流转

| 状态 | 含义 | 谁负责维护 |
| --- | --- | --- |
| `Todo` | 已排入看板、还没开始（默认值） | 自动加入时设置 |
| `In Progress` | 正在开发/撰写 | 执行人开始工作时自己拖 |
| `Review` | PR 已提交，等待评审/复审 | 执行人提 PR 后拖入 |
| `Blocked` | 被依赖、决策或他人工作阻塞 | 执行人拖入并写依赖 |
| `Done` | PR 已合并并完成验收 | 工作流自动；负责人兜底 |

**流转规则**

```
Todo → In Progress → Review → Done
             ↓            ↓
          Blocked ────────┘（解除后回到原状态）
```

- 一张卡同一时间只在一个状态，不允许用评论代替状态流转。
- **Done 的条件是 PR 已合并**；只“本地做完”不是 Done。
- 被阻塞时进入 `Blocked`，解除后回到进入 Blocked 之前的状态。
- 不允许跳过 `Review` 直接进 `Done`（紧急回滚除外，需在 Issue 说明原因）。

---

## 三、4 个视图

| 视图 | 布局 | 筛选 | 用途 |
| --- | --- | --- | --- |
| `本轮看板` | Board | 无 | 全量任务按状态分列，总览 |
| `待评审` | Table | `status:Review` | 列出待评审的 PR/任务，含 PR 链接、评审安排、截止日期 |
| `我的任务` | Table | `assignee:@me` | 每人查看自己负责的任务 |
| `阻塞与依赖` | Table | `status:Blocked` | 集中查看被阻塞任务及依赖备注 |

---

## 四、字段说明

| 字段 | 类型 | 取值/写法 | 填写时机 |
| --- | --- | --- | --- |
| `Status` | 单选项（内置） | Todo / In Progress / Review / Done / Blocked | 随任务进展实时更新 |
| `Assignees` | 内置人员 | 1 名主负责人 | 认领任务时设置 |
| `Iteration` | 迭代 | `第11周`（Dec 02–08）、`第12周`、`第13周` | 周会排期时选 |
| `Priority` | 单选项 | `High` / `Medium` / `Low` | 排期时设置，不要全员 High |
| `Due date` | 日期 | 该周验收节点，如 Dec 08 | 排期时设置 |
| `Review assignment` | 文本 | `主审：@账号；复审：@账号` | 提 PR、进入 Review 前填写 |
| `Dependency reference` | 文本 | `依赖 #41`、`被 #52 阻塞` | 存在依赖或被阻塞时填写 |

**优先级建议**：主线功能（题库录入 → 组卷 → 发布 → 考试 → 交卷 → AI 初评 → 复核 → 成绩发布 → 查分）用 `High`；配套校验、CI、文档用 `Medium` / `Low`。

**评审人规则**（来自 `agent-rules.md`）：
- 至少 1 名**非作者**的模块 owner；
- 契约类文件（`spec/`、`adr/`、接口契约）还必须由**集成负责人**评审；
- 正式评审结论必须发生在 GitHub PR 上（Approve / Request changes），群聊表态不算。

---

## 五、每周配合流程

| 时间 | 动作 | 谁 |
| --- | --- | --- |
| 周会 | 确认本周任务，填 `Iteration`、`Priority`、`Due date`、`Assignees` | 负责人 + 全员 |
| 开发中 | 卡片拖入 `In Progress`；有依赖立即写 `Dependency reference` | 执行人 |
| 提 PR | PR 绑定 Issue；卡片拖入 `Review`；填写 `Review assignment` | 执行人 |
| 评审 | 在 PR 上给正式结论；需要修改则评论具体项 | 评审人 |
| 合并后 | 确认卡片变 `Done`；未变则手动修正 | 负责人 |
| 周五 | 清理已归档卡片；把 Blocked 项列入下周风险 | 负责人 |

### 卡片填写示例（以 #44 为例）

| 字段 | 值 |
| --- | --- |
| Status | `In Progress` |
| Assignees | `Ransoo-1019` |
| Iteration | `第11周` |
| Priority | `High` |
| Due date | `Dec 08` |
| Review assignment | `主审：@causalwill；复审：@Eternity1022` |
| Dependency reference | `依赖 #41`（如有） |

---

## 六、已启用的自动化

| 工作流 | 触发 → 动作 | 状态 |
| --- | --- | --- |
| Auto-add to project | 新建/更新的开放 Issue 和 PR → 自动加入 Project（仓库 `ai-exam-system`，筛选 `is:issue,pr is:open`） | 启用 |
| Item added to project | 条目加入 → `Status = Todo` | 启用 |
| Pull request merged | PR 合并 → `Status = Done` | 启用 |
| Item closed | Issue/PR 关闭 → `Status = Done` | 启用 |
| Auto-add sub-issues to project | 子 Issue → 自动加入 | 启用 |
| Auto-close issue | Issue 关闭规则 | 启用 |
| Auto-archive items | 自动归档已完成项 | 启用 |

**约定**：`Review` 状态不自动化，由执行人提 PR 后手动拖入；其余自动化只做机械流转，不替代人工排期和评审。

---

## 七、维护纪律

1. **不随意改结构**：状态选项、字段、视图由项目负责人统一维护；新增/删除字段前先在周会确认。
2. **不删状态选项**：删除会同步清空已有卡片的该字段值，且不可撤销。
3. **责任人唯一**：每张卡只有 1 名 Assignee；评审人写在 `Review assignment`，不占用 Assignee。
4. **Issue 先行**：所有任务先建 Issue，再由工作流加入看板；不直接在 Project 里手建孤立卡片。
5. **PR 绑定 Issue**：PR 描述首行 `Closes #编号`；关联其他 Issue 用 `Refs #N`。
6. **看板为准**：周报、站会、验收都以看板卡片状态为准；Issue 已关闭但卡片未动的，Owner 当天修正。

---

## 八、常见问题

**Q：卡片上看不到 “Linked pull requests” / “Development” 区块？**
A：只有 Issue 关联了 PR 才会显示。没有区块说明该任务还没有 PR，保持 `Todo`/`In Progress` 即可。

**Q：能不能补建第 10 周的迭代？**
A：不能。GitHub 迭代的日期只能选今天及以后，`Nov 25 – Dec 1` 无法补建。第 10 周收尾任务 `Iteration` 留空，靠 `Status` 跟踪；需要周次标识时写在 Issue 标题或 `Dependency reference`。

**Q：为什么评审人字段叫 `Review assignment` 而不是 `Reviewer`？**
A：`Reviewer` 是 GitHub 保留字，无法作为字段名。

**Q：PR 合并了但卡片还在 Review？**
A：检查 PR 是否绑定了该 Issue（`Closes #N`）；没有绑定的不会自动流转，手动拖到 `Done` 并补关联。

**Q：`Sync with issue status` 要不要开？**
A：当前保持关闭。卡片状态由看板工作流维护；开启后 Issue 的 open/closed 会反向覆盖看板状态，容易与评审流程冲突。

---

## 九、变更记录

| 日期 | 变更 |
| --- | --- |
| 2026-10-31 | 看板创建，初始 5 列：Backlog / This Week / In Progress / Review / Done |
| 2026-12-03 | 状态改为 Todo / In Progress / Review / Done / Blocked；新增 Iteration（第11–13周）、Priority、Due date、Review assignment、Dependency reference；建立 4 个视图；Auto-add 工作流扩展到 PR |
