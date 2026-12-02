# 第 9 周 Issue #46–#50 补充段评审记录

| 项目 | 内容 |
| --- | --- |
| PR 号 / 分支 | #66 / `docs/review-week9-46-50` |
| 作者 | 左恩东（@MoLuoOVO） |
| 记录起草方式 | Agent 辅助起草（人工逐条核对） |
| 结论责任人 | 左恩东（@MoLuoOVO） |
| 人工确认 | 左恩东，2026-12-02 |
| 评审日期 | 2026-11-29（初版）；2026-12-02（整改） |
| 评审对象 | Issue #46–#50 第 9 周补充段（被评审人：王麒博 @aawebai） |

> 行号依据：本文件所引行号基于 contract-v0.2 当前版本与 main 分支现行文件；#65 合并后如有位移，需复查并更新。

## 结论

五单复核通过。主 AC 明确，风险绑定（编号 + 缓解措施 + 登记责任人）齐全，19 条第 10 周证据用例均含用例名、断言与对应 AC。

> 上述 19 条均为第 10 周待执行用例（Issue 原文标注“待执行；以下 Maven 命令为首个实现 PR 拟落地的入口”）。本次评审核对其用例名、断言内容与 AC 映射，不代表已执行、已通过或已验证。

## 组长指定三项核对

1. R-04 / R-09（左恩东为登记责任人）：#48 的 R-04 写明 reviewedScore IS NULL 写回条件并保留 aiScore 原值，对应 AC-13（E48-4）；#49 的 R-09 写明整场事务发布、失败回滚，对应 AC-9（E49-1）与 AC-10（E49-2/3/4）。均非仅写编号。
2. 契约可实现性：#47 的整题拒绝由 contract-v0.2.md:31/32/34 支撑；#48 的条件写回由 contract-v0.2.md:27（AI_RESULT_DISCARDED）与 :48（尝试号回写保护）支撑。
3. #49 的 AC-14 未漏：顶部已绑定，E49-5 覆盖纳入待复核总数、不得绕过发布检查、人工确认 0 分三条要求。

## #46 补充核对依据（实现 AI 初评与结果复用）

- **AC 绑定**：module-03-grading.md:66（AC-1）、:67（AC-2，主 AC）、:68（AC-3）。Issue #46 原文标注“module-03 AC-2（主 AC）”。
- **风险绑定**：R-02（docs/dependency.md:96）“DeepSeek 超时、限流、响应慢”，应对为 30 秒超时 + 有限重试 + 失败转人工（ADR-003），登记责任人左恩东 / 王麒博，验证方式列为“SP-01 + grading NFR-4”。Issue #46 正文的风险绑定与此一致。
- **证据核对（第 10 周待执行）**&#8203;：E46-1 → AC-1（GradeTriggerIT.onlySubmitted：DRAFT 答卷返回 4xx，模型调用数为 0，无有效评分记录，原答案不变；本人试卷的 SUBMITTED 答卷进入 PENDING）；E46-2 → AC-2（GradeTriggerIT.scoreByRubric：模型替身返回 R1 命中 6 分、R2 未命中 0 分；状态依次 NOT_STARTED → PENDING → SUCCEEDED；逐点 ID、命中、分数、理由与整体理由完整，aiScore=6，reviewedScore 为空，成绩未发布）；E46-3 → AC-3（GradeTriggerIT.reuseSucceeded，Issue 原标注为“AC-3，AC-13：T8 + T10 + T11 联测”：初评成功后重复触发并刷新，模型累计调用 1 次，同一答卷同一题只有 1 条 GradeResult，返回原建议，已有确认分不变）。三条用例名与 `-Dtest=` 写法一致。
- **说明**：AC-1 中“DRAFT 拒绝的具体错误码”在 module-03-grading.md:66 标注“待第 6.3 节确认”，E46-1 写“返回 4xx”不绑定具体码，与 spec 现状一致。

## #50 补充核对依据（实现学生查分与访问隔离）

- **AC 绑定**：module-03-grading.md:76（AC-11，主 AC）、:77（AC-12）。Issue #50 原文标注“module-03 AC-11（主 AC）”。
- **风险绑定**：R-10（docs/dependency.md:104）“JWT 有效期与刷新策略未定（TBD-08）”，应对为“至少覆盖单场考试时长”，登记责任人李昕彤，验证方式为“配置评审 + 登录/过期测试”。Issue #50 正文写明与 #42 核对 JWT 有效期覆盖单场考试、联测失效凭证的 401 路径。
- **证据核对（第 10 周待执行）**&#8203;：E50-1 → AC-11 发布前（ScoreViewIT.denyBeforePublication：S1 在整场发布前查询本人成绩，返回 403 SCORE_NOT_PUBLISHED，响应不含逐题分或总分）；E50-2 → AC-11 发布后（ScoreViewIT.showOwnReviewedScores：逐题确认分、复核意见及汇总分与本人记录一致；响应不含他人数据、aiScore、aiReason、rubricHits、参考答案或评分点）；E50-3 → AC-12 越权（ScoreViewIT.denyCrossAccount：S2 请求 S1 成绩，T2 访问、复核或发布 T1 的数据，均返回 403 FORBIDDEN，不泄露目标数据，模型调用数、复核和发布记录不变）；E50-4 → AC-12 失效凭证与不存在资源（ScoreViewIT.rejectExpiredOrMissing：失效 JWT 返回 401 UNAUTHORIZED，有权限的 T1 请求不存在的答卷返回 404 ANSWER_SHEET_NOT_FOUND，均无目标数据、模型调用或写入）。
- **说明**：AC-12 的 When 列共列四类场景（S2 访问 S1 结果；T2 访问 / 复核 / 发布 T1 数据；失效 JWT 请求；T1 请求不存在答卷），E50-3 覆盖前两类，E50-4 覆盖后两类，无遗漏。

## 提醒（不阻塞通过）

- G-06（module-03-grading.md:150）尚未定稿，E49-1/2 的“可见/不可见”断言需在接口冻结前确定发布标识，不能借 Paper.status 或 finalScore 判断。
- 第 10 周执行前，命令中的测试类首字母大小写请与实际类名保持一致（本次五单原文中用例名与 -Dtest= 一致）。
- 契约 v0.2 已定义 409 `ANSWER_NOT_SUBMITTED`（contract-v0.2.md:24，“对草稿答卷请求初评或复核”），而 module-03-grading.md:66 的 AC-1 仍写“具体错误码待第 6.3 节确认”，两处未同步。E46-1 现用“4xx”为保守写法，第 10 周实现前请确认按 409 断言。

## 依据

spec/module-03-grading.md:66-79（AC-1～AC-14）、:135-156（第 6.3 节未决项，G-06 见 :150）；docs/dependency.md:93-108（风险表，R-02 见 :96、R-10 见 :104）；spec/contract-v0.2.md:10-50。

> 行号依据：本文件所引行号基于 contract-v0.2 当前版本与 main 分支现行文件；#65 合并后如有位移，需复查并更新。

## 整改与复查

| 整改项 | 责任人 | 状态 | 复查人 / 日期 |
| --- | --- | --- | --- |
| 补充 #46、#50 的具体核对依据（对应 AC / 行号） | 左恩东 | 已完成，2026-12-02 | 待 @Eternity1022 复审 |
| 文件头增加“记录起草方式”与“人工确认”字段（对齐 `docs/review/pr-template.md`） | 左恩东 | 已完成，2026-12-02 | 待 @Eternity1022 复审 |
| “依据”处注明行号基于 contract-v0.2、#65 合并后复查更新 | 左恩东 | 已完成，2026-12-02 | 待 @Eternity1022 复审 |
