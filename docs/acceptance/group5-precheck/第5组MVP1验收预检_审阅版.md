# 第 5 组 MVP1 验收预检（修订版）

> 本地预检草稿，不提交对方仓库。原稿预检时间：2026-12-05 21:55；修订时间：2026-12-05 23:40（Asia/Shanghai）。
> 修订依据：会前复审意见（PR 事实核对、S4-3 口径统一、无证据项归口）。修订点见文末「修订说明」。

## 版本与复核

- 仓库：https://github.com/yrqq-190/campus-career-platform
- 文档版本：main@83a9a04873fe4f51ad5036402c9be9202d37d0f0（验收当天以最新 main 为准）
- 演示 tag：mvp1-demo，tag 对象 43319a187bea9389e3f937cea4ef86d3688edf97 → commit 266b26378a4fd46967fe23e0d94d8317ec878fc7
- 远端 tag 核对：`git ls-remote --tags` 仅返回 mvp1-demo（轻量/附注两行指向同一对象），未发现第二个 tag
- 本地复核：mvn -B test @ 83a9a04，Tests run 141，Failures 0，Errors 0，Skipped 0；Java 17.0.20.1；Maven 3.9.16
  - 原始命令输出日志待附（P1）；未附前该数字按「记录人自述」采信，不单独作为通过依据
- 结论口径：无证据不通过；截图单独出现时记为未验证或需现场；负向判断（无端点/无类）同样要留扫描证据

## 预检汇总

- 54 条 AC：通过 28，整改 25，未验证 0，豁免 1（合计 54）。
- 17 篇 PR（对应 14 个 PR）：
  - 严格口径（默认）：通过 1（pr-140），整改 16。
  - 宽松口径（认「Agent 辅助起草章节」）：通过 5（pr-140/153/155/156/163），整改 12。
  - 两套口径的差异集中在 S4-3，需会上先定口径再逐篇落结论（见疑点 #7）。
- 建议结论：**整改（非阻塞）**。可启动、演示路径存在，但有 28 条 AC 有证据、M4/M6/M8 整模块未实现、M7 外链能力缺失、S4 五项在多数 PR 上不完整，达不到「整体通过」。
- 与对方自评差异：对方记为可演示 29 条，我方通过 28 条；差异见第 4 节。

## 1. 54 条 AC 预检表

| AC 编号 | 模块 | 类型 | 预期 / 判定点 | 端点 | 对方证据位置 | 预检结论 | 现场抽查 | 疑点备注 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| M1-AC-1 | M1 简历解析 | 正常 | 完整链路解析成功 | POST /api/v1/resumes | ResumeControllerTest.java:42-64；ResumeArchiveControllerTest.java:264-301；docs/demo/mvp1-demo-script.md:62-76 | 通过 | 是 | 本地 141 项测试全绿；现场复核上传返回 201、PENDING_CONFIRM 与四类字段。 |
| M1-AC-2 | M1 简历解析 | 正常 | 确认后写入并在下游生效 | POST /api/v1/resumes/confirm | ResumeArchiveControllerTest.java:109-147,219-301；ProfileResumeEndToEndTest.java:54-101 | 通过 | 否 | 确认、current 读回和画像侧读取均有自动化覆盖。 |
| M1-AC-3 | M1 简历解析 | 边界 | 文件大小上限 10MB → 413 | POST /api/v1/resumes | ResumeFileValidatorTest.java:33-49；ResumeControllerTest.java:67-75 | 通过 | 是 | 恰好 10MB 放行、10MB+1KB 返回 413 RESUME_TOO_LARGE 均有测试。 |
| M1-AC-4 | M1 简历解析 | 边界 | 四类字段部分为空仍 201 | POST /api/v1/resumes | ResumeParseFallbackControllerTest.java:147-160；ResumeParseSchemaTest.java:136-149 | 通过 | 否 | 项目与实习为空数组时字段仍存在，上传返回 201。 |
| M1-AC-5 | M1 简历解析 | 异常 | 格式不支持或不可读 → 415 | POST /api/v1/resumes | ResumeControllerTest.java:77-102；ResumeFileValidatorTest.java:51-96 | 通过 | 是 | PNG、加密 DOCX、伪装 PDF/DOCX 与零字节文件均有覆盖。 |
| M1-AC-6 | M1 简历解析 | 异常 | 30s×3 后 504 PARSE_TIMEOUT | POST /api/v1/resumes | ResumeParseFallbackControllerTest.java:80-102；ParseRetryPolicyTest.java:20-36 | 通过 | 否 | 测试用毫秒级桩加速，策略测试固定 30s×3、92s 上限。 |
| M1-AC-7 | M1 简历解析 | 异常 | 模型输出不合法 → 502，不重试 | POST /api/v1/resumes | ResumeParseFallbackControllerTest.java:104-131；ResumeParseServiceTest.java:96-124 | 通过 | 否 | 自然语言与缺必填字段均返回 502；断言只调用模型 1 次。 |
| M1-AC-8 | M1 简历解析 | 异常 | 未抽到有效字段 → 422 | POST /api/v1/resumes | ResumeParseFallbackControllerTest.java:133-145；ResumeParseServiceTest.java:126-141 | 通过 | 否 | 全空结果返回 422 NO_VALID_FIELD，不写暂存区。 |
| M1-AC-9 | M1 简历解析 | 异常 | 失败时现有档案不被破坏 | 全部 M1 端点 | ResumeParseFallbackControllerTest.java:162-191；ResumeParseServiceTest.java:143-152 | 通过 | 否 | 覆盖暂存内容与已确认档案两条保护路径。 |
| M2-AC-1 | M2 画像 | 正常 | 答完 30 题得六维分数 | POST /api/v1/holland/submissions | QuizControllerTest.java:141-158；HollandScorerTest.java:67-95 | 通过 | 是 | 六维为 0–100，每维 5 题可回溯；现场复跑提交并核对。 |
| M2-AC-2 | M2 画像 | 正常 | 画像四项输出齐全 | GET /api/v1/holland/profile | ProfileSynthesizerTest.java:34-111；docs/review/pr-121.md 第四节；docs/acceptance/mvp1-patch-list.md:16-17,24 | 整改 | 否 | 真实链路拿不到意向城市/期望行业：仓库只有 GET /holland/profile，无写入端点，测试靠注入值构造 Given。pr-121.md 已把该项列为阻塞「AC-2 的 Given 条件永远无法在系统里复现」；对方验收表对该条只给 200、未列四项字段值。次要：expected_industry 仍为 VARCHAR(128)，与另三项 JSON 不一致（pr-153.md 已单开 Issue）。 |
| M2-AC-3 | M2 画像 | 正常 | 重新生成后旧画像被替换 | POST /api/v1/holland/profile/regenerate | ProfileControllerTest.java:107-136；MybatisProfileRepositoryTest.java:60-129 | 通过 | 否 | 重新生成后读回新画像；仓储整体替换路径已有测试。 |
| M2-AC-4 | M2 画像 | 边界 | 中途退出可续答 | PUT /api/v1/holland/answers | QuizControllerTest.java:68-84 | 通过 | 否 | 后端恢复 1–17 题作答并将第 18 题保持未答。 |
| M2-AC-5 | M2 画像 | 边界 | 技能缺失时返回降级标记 PROFILE_SKILL_MISSING | GET /api/v1/holland/profile | ProfileControllerTest.java:89-104；ProfileSynthesizerTest.java:125-160 | 通过 | 否 | 无简历与技能为空两种情形均返回降级标记。 |
| M2-AC-6 | M2 画像 | 异常 | 未答完提交 → 422 QUIZ_INCOMPLETE | POST /api/v1/holland/submissions | QuizControllerTest.java:119-139 | 通过 | 是 | 少答 20 题时返回 422 并附带缺失题号；现场可少答一题复跑。 |
| M2-AC-7 | M2 画像 | 异常 | 重复提交 → 409 QUIZ_DUPLICATE_SUBMIT | POST /api/v1/holland/submissions | QuizControllerTest.java:160-187；docs/demo/mvp1-demo-script.md:97-102 | 通过 | 否 | 重复提交及提交后修改作答均被阻断。 |
| M2-AC-8 | M2 画像 | 异常 | 计分无法回溯 → 500 SCORE_NOT_TRACEABLE | POST /api/v1/holland/submissions | ProfileSynthesizerTest.java:164-181；ProfileExceptionAdvice.java:36-43；docs/acceptance/mvp1-acceptance.md:61 | 整改 | 是 | 对方验收表第 61 行自认「未实现、无触发路径」（HollandScorer 自注该分支在 T5 接），现有证据仅为异常映射与单元级拒绝。按「未实现即整改」归口（原稿记未验证，已修正）；现场做一次 HTTP 探测留证。 |
| M3-AC-1 | M3 推荐 | 正常 | 卡片展示「命中 X 技能」理由 | GET /api/v1/jobs/recommendations | JobRecommendationControllerTest.java:60-92；docs/demo/mvp1-demo-script.md:186 | 通过 | 是 | 命中技能按岗位要求顺序展示；现场打开推荐列表核对。 |
| M3-AC-2 | M3 推荐 | 边界 | 无技能 → 200 空态 + PROFILE_SKILL_MISSING | GET /api/v1/jobs/recommendations | JobRecommendationControllerTest.java:114-135 | 通过 | 否 | 无技能与完全无档案两种情形均已区分。 |
| M3-AC-3 | M3 推荐 | 异常 | 外链失效 → 404 JOB_LINK_INVALID + 重检链接 | GET /api/v1/jobs/{jobId}/link | JobRecommendationControllerTest.java:94-111,153-175；docs/demo/mvp1-demo-script.md:97-103 | 通过 | 是 | J003 返回 404 + retryKeyword/retryUrl，J001 对照 200。 |
| M3-AC-4 | M3 推荐 | 异常 | 演示数据带「演示数据」标识 | GET /api/v1/jobs/recommendations | JobRecommendationItem.java:19-25；JobPosting.java:15；docs/demo/mvp1-demo-script.md:186 | 通过 | 是 | isDemo 由 @JsonProperty 钉死，固定岗位为 true；但 src/test 全目录 grep isDemo 为 0 命中，唯一证据是对方演示脚本的响应原文。现场须核对一次真实响应体的 isDemo，否则降为未验证。 |
| M3-AC-5 | M3 推荐 | 边界 | 技能完整但无命中 → 200 空态 | GET /api/v1/jobs/recommendations | JobRecommendationControllerTest.java:138-151 | 通过 | 否 | 无命中时 status 不出现，与 AC-2 的降级态可区分。 |
| M4-AC-1 | M4 投递 | 正常 | 已查看 → 已约面 允许流转 | PATCH /api/v1/applications/{id} | docs/acceptance/mvp1-patch-list.md:13,22；main@83a9a04 无 ApplicationController | 整改 | 是 | 扫描 main@83a9a04：src/main/java 下仅 6 个 Controller（Resume/Quiz/Profile/JobRecommendation/MockInterview/InterviewNote），无 applications 映射。现场点该接口并记录实际状态码。 |
| M4-AC-2 | M4 投递 | 边界 | 重复登记 → 409 ALREADY_APPLIED | POST /api/v1/applications | docs/acceptance/mvp1-patch-list.md:13,22 | 整改 | 否 | 端点与业务实现缺失；ADR-001 的并发实测属探针证据，不能替代端点。 |
| M4-AC-3 | M4 投递 | 异常 | 非法流转 → 409 INVALID_STATUS_TRANSITION | PATCH /api/v1/applications/{id} | docs/acceptance/mvp1-patch-list.md:13,22 | 整改 | 是 | 无状态机与端点；现场抽查预期为整改证据。 |
| M4-AC-4 | M4 投递 | 异常 | 返回页面不自动变「已投递」 | 前端 | docs/acceptance/mvp1-acceptance.md:70 | 整改 | 否 | 前端仅有骨架（#164），无投递业务页。 |
| M4-AC-5 | M4 投递 | 正常 | 已投递 → 已约面 允许流转 | PATCH /api/v1/applications/{id} | docs/acceptance/mvp1-patch-list.md:13,22 | 整改 | 否 | 无正式状态流转实现。 |
| M5-AC-1 | M5 模拟面试 | 正常 | 成功开启面试 | POST /api/v1/mock-interviews | MockInterviewStartAC4Test.java:30-57；docs/demo/mvp1-demo-script.md | 通过 | 是 | 会话创建返回 201、sessionId 与首题；现场开启一次。 |
| M5-AC-2 | M5 模拟面试 | 正常 | 单题作答与评分 | POST /api/v1/mock-interviews/{id}/answers | MockInterviewAnswerAC2Test.java:30-58 | 通过 | 否 | 返回 0–100 分数与下一题。 |
| M5-AC-3 | M5 模拟面试 | 正常 | 生成报告并归档（幂等） | POST /api/v1/mock-interviews/{id}/report | MockInterviewReportAC3Test.java:41-95；docs/demo/mvp1-demo-script.md | 通过 | 否 | 完整报告、重复归档同结果与未答完 409 均有测试。 |
| M5-AC-4 | M5 模拟面试 | 异常 | JD 为空 → 400 JD_REQUIRED | POST /api/v1/mock-interviews | MockInterviewStartAC4Test.java:30-48 | 通过 | 是 | 空对象与过短 JD 均返回 400 JD_REQUIRED。 |
| M5-AC-5 | M5 模拟面试 | 边界 | 回答极短且零命中 → 记 0 分 | POST /api/v1/mock-interviews/{id}/answers | MockAnswerScorer.java:87-91；MockInterviewAnswerAC5Test.java:33-44；docs/acceptance/mvp1-acceptance.md:76 | 通过 | 是 | 代码分支成立（零命中直接返回 0 + PARTIAL），但测试第 41 行只断言 score>=0，未断言等于 0；对方验收表记载实测「不知道」→ score=0。现场复跑并截图，方可维持通过。 |
| M5-AC-6 | M5 模拟面试 | 异常 | 网络中断 → 草稿保留、不记 0 分 | 前端 | docs/acceptance/mvp1-acceptance.md:77 | 整改 | 是 | 前端仅骨架，无 localStorage 草稿恢复业务页。 |
| M6-AC-1 | M6 提醒 | 正常 | 成功登记面试 | POST /api/v1/interviews | docs/acceptance/mvp1-patch-list.md:14,22；main@83a9a04 无 InterviewController | 整改 | 是 | 扫描 main@83a9a04：无 interview 业务包与控制器。现场探测该端点确认为无实现。 |
| M6-AC-2 | M6 提醒 | 正常 | 触发多级提醒（5 节点） | 调度器 | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无面试模块与提醒调度实现。 |
| M6-AC-3 | M6 提醒 | 正常 | 触发复盘提醒 | 调度器 | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无复盘提醒实现。 |
| M6-AC-4 | M6 提醒 | 正常 | 导出 .ics 日历文件 | GET /api/v1/interviews/{id}/calendar | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无 .ics 端点。 |
| M6-AC-5 | M6 提醒 | 异常 | 取消后阻断提醒 | PATCH /api/v1/interviews/{id} | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 是 | 无取消与阻断实现；现场抽查可留整改证据。 |
| M6-AC-6 | M6 提醒 | 异常 | 发送失败重试 3 次 → 500 | 调度器 | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无发送失败重试链。 |
| M6-AC-7 | M6 提醒 | 异常 | 定时任务重复触发 → 幂等拦截 | 调度器 | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无定时任务与幂等拦截。 |
| M6-AC-8 | M6 提醒 | 边界 | 基准缺失（无出发时间）降级 | POST /api/v1/interviews | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无登记端点，无法验证降级。 |
| M6-AC-9 | M6 提醒 | 边界 | 改期后提醒重算，旧提醒失效 | PATCH /api/v1/interviews/{id} | docs/acceptance/mvp1-patch-list.md:14,22 | 整改 | 否 | 无改期与重算实现。 |
| M7-AC-1 | M7 面经 | 正常 | 筛选实时返回，仅外链不含正文 | GET /api/v1/interview-notes | InterviewNoteListAC1Test.java:30-99；InterviewNoteNullFieldTest.java:44-81 | 通过 | 是 | 方向、来源、岗位关键词、分页与无正文字段均有测试。 |
| M7-AC-2 | M7 面经 | 正常 | 外链有效 → 打开原发布页 | GET /api/v1/interview-notes/{id}/reachability | docs/acceptance/mvp1-acceptance.md:88；main@83a9a04 无 reachability 映射 | 整改 | 否 | InterviewNoteController 仅类级 @RequestMapping 与列表 @GetMapping，无 /reachability；列表 url 只能由前端直接打开。 |
| M7-AC-3 | M7 面经 | 边界 | 无匹配或画像方向缺失 → 空态不崩 | GET /api/v1/interview-notes | InterviewNoteListAC3Test.java:36-91；InterviewNoteNullFieldTest.java:44-81 | 通过 | 否 | 无匹配、无画像方向、可空字段与重新筛选均有覆盖。 |
| M7-AC-4 | M7 面经 | 异常 | 外链失效 → 兜底提示 + 标记来源 | GET /api/v1/interview-notes/{id}/reachability | docs/acceptance/mvp1-acceptance.md:90；InterviewNote.java:18-29 | 整改 | 是 | linkStatus 为固定数据字段，无实时探测与同关键词重检端点。 |
| M7-AC-5 | M7 面经 | 异常 | 演示数据带标识，不与真实混用 | GET /api/v1/interview-notes | InterviewNoteView.java:14-31；InMemoryInterviewNoteRepository.java:34；docs/acceptance/mvp1-acceptance.md:91 | 通过 | 是 | 视图稳定输出 isDemo、固定样例含独立演示记录；但 src/test 无 isDemo 断言，证据为对方自述。现场核对一次列表响应体。 |
| M8-AC-1 | M8 看板 | 正常 | 四分区聚合完整链路 | GET /api/v1/dashboard | docs/acceptance/mvp1-patch-list.md:15,22；main@83a9a04 无 DashboardController | 整改 | 是 | 无 dashboard 包与控制器，db 侧只有 v_dashboard 视图而无读取代码。现场探测确认未实现。 |
| M8-AC-2 | M8 看板 | 正常 | 看板不提供编辑，跳回源模块 | GET /api/v1/dashboard | docs/acceptance/mvp1-patch-list.md:15,22 | 整改 | 否 | 无看板页面与接口。 |
| M8-AC-3 | M8 看板 | 边界 | 部分分区无数据 → 空态，其余正常 | GET /api/v1/dashboard | docs/acceptance/mvp1-patch-list.md:15,22 | 整改 | 否 | 无四分区聚合实现。 |
| M8-AC-4 | M8 看板 | 正常 | 突出「已投递未约面」「约面未复盘」 | GET /api/v1/dashboard | docs/acceptance/mvp1-patch-list.md:15,22 | 整改 | 否 | 无看板与 M4/M6 数据来源。 |
| M8-AC-5 | M8 看板 | 豁免 | 就业中心账号只读（依赖 MVP2 登录；MVP1 按 NFR-3 验收） | — | spec/mvp1-scope.md:111,120 | 豁免 | 否 | 按 spec 明确豁免，引用 NFR-3；不得改记通过或未验证。 |
| M8-AC-6 | M8 看板 | 异常 | 访问他人看板 → 403 DASHBOARD_FORBIDDEN | GET /api/v1/dashboard | docs/acceptance/mvp1-patch-list.md:15,22 | 整改 | 是 | 无端点，ErrorCode 也无 DASHBOARD_FORBIDDEN（全仓仅有文档与 db/grants.sql 提及）。 |
| M8-AC-7 | M8 看板 | 异常 | 分区加载失败 → 重试入口，与空态区分 | GET /api/v1/dashboard | docs/acceptance/mvp1-patch-list.md:15,22 | 整改 | 否 | 无看板实现。 |

## 2. 17 篇 PR 五项草稿

**S4-3 口径（必须先定）**：预检默认「严格口径」——只认 PR 上的独立 Agent 评审评论/会话记录（如 #140 的 `7196200330`），不认记录人自行书写的「Agent 评审章节」。若会上改用「宽松口径」（认 Agent 辅助起草章节），通过数由 1 篇回到 5 篇。

| 记录文件 | PR | 关联 Issue/spec | S4-1 关联 | S4-2 测试证据 | S4-3 Agent 评审 | S4-4 人工裁决 | S4-5 整改复查 | 我方预检结论 | 现场核对点 | GitHub 终态 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| pr-01.md | #119 | #103；module-01 AC-1/2/6/7/8 拆分，后续由 #127/#140 闭合 | 通过 | 通过：记录有 13/13 测试与 curl 表，未独立复跑 | 整改：无 Agent 评审记录；人工 8 条准入不能替代 S4-3 | 通过：卢果、赵蔚 APPROVED，作者为贾小舒 | 通过：后续拆分项分别闭合并合并 | 整改 | 打开 PR 页面，确认无 Agent 记录；核对后续 #127/#140 证据链。 | 已合并 6090b4d3 |
| pr-02.md | #120 | #105；module-02 AC-1/4/6/7 | 通过 | 通过：记录 31/31 测试与关键断言，未独立复跑 | 整改：无 Agent 评审记录 | 通过：卢果 APPROVED，作者为贾小舒 | 通过：无独立整改项，合并终态已确认 | 整改 | 打开 PR 页面核对无 Agent 记录，并确认后续 reviewer 未补评。 | 已合并 36bdbd1d |
| pr-03.md | #121 | #106；module-02 AC-2/3/5/8 | 通过 | 通过：记录 50/50 测试与断言 | 整改：无 Agent 评审记录 | 通过：卢果、陈雪 APPROVED，作者为贾小舒 | 通过：无新增代码整改项；代码随 #127 进 main | 整改 | 核对本记录无 Agent 证据；确认 #121 关闭未合并、代码由 #127 承接。 | 已关闭未合并；代码经 #127 |
| pr-113.md | #113 | #110；module-03 AC-1/2/3/5 骨架 | 整改：首行格式不符，AC 覆盖不全 | 整改：未执行测试，无命令输出 | 整改：无 Agent 评审记录 | 未验证：GitHub API 无正式 review，记录仅 COMMENT | 未验证：3 个阻塞项无独立复查记录 | 整改 | 现场打开 PR 页面，核对 3 个阻塞项及合并前返修证据。 | 已合并 35ccdeca |
| pr-116.md | #116 | #108；module-07 AC-1/3/4/5 骨架 | 通过 | 通过：复审含逐行静态证据 | 整改：无 Agent 评审记录 | 通过：颜睿卿 COMMENTED→APPROVED，作者为熊尚华 | 通过：3 个阻塞项返修后复审闭合 | 整改 | 核对首轮 3 阻塞与复审批准；确认无 Agent 记录。 | 已合并 1f3c547c |
| pr-119.md | #119 | #103；公共响应体与 module-01 AC-1/5 | 通过 | 整改：仅评审意见，无测试命令输出 | 整改：无 Agent 评审记录 | 通过：PR 页面有赵蔚、陈雪 APPROVED | 通过：属补充记录，无独立整改项 | 整改 | 打开 PR 页面核对两次 APPROVED 及本文字补充记录。 | 已合并 6090b4d3 |
| pr-120.md | #120 | #105；module-02 AC-1/4/6/7 | 通过 | 整改：未附可复现命令输出 | 整改：无 Agent 评审记录 | 通过：PR 页面有陈雪、卢果批准路径 | 未验证：记录停在 COMMENT，文档内无回写复查 | 整改 | 核对 AC 表、批准事件与合并终态；无 Agent 记录。 | 已合并 36bdbd1d |
| pr-121.md | #121 | #106；module-02 AC-2/3/5/8 | 通过 | 通过：记录 mvn 50/50 | 整改：无 Agent 评审记录 | 通过：PR 页面有 3 条 APPROVED，作者为贾小舒 | 通过：无新增整改项；关闭后由 #127 承接代码 | 整改 | 核对 PR 关闭未合并及 #127 承接关系。 | 已关闭未合并；代码经 #127 |
| pr-124.md | #124 | #114；module-05 契约骨架 | 整改：首行与覆盖信息不完整 | 整改：骨架未执行测试 | 整改：无 Agent 评审记录 | 未验证：pr-124.md 结论为 COMMENT，列 6 项阻塞，无后期 APPROVED 事件 | 未验证：原评审缺项较广，无完整复查记录 | 整改 | 打开 PR 页面核对六项阻塞是否逐项返修；记录内无 APPROVED，不能以「已合并」反推批准。 | 已合并 6940cdb6 |
| pr-125.md | #125 | #115；module-06 契约骨架 | 通过 | 整改：无测试命令 | 整改：无 Agent 评审记录 | 未验证：pr-125.md 结论为 COMMENT（4 条非阻塞建议），无 APPROVED 事件记录 | 通过：非阻塞建议，无硬整改项 | 整改 | 打开 PR 页面确认审批链：若存在 APPROVED 事件则改通过并补事件 ID，否则维持整改。 | 已合并 60eda732 |
| pr-127.md | #127 | #104；module-01 AC-6/7/8/9 | 通过 | 通过：记录 80/80 测试与命令 | 整改：无 Agent 评审记录 | 通过：陈雪、熊尚华 APPROVED，作者为贾小舒 | 通过：COMMENT 后返修并获两次 APPROVED | 整改 | 核对 COMMENT→APPROVED 时间线及 rebase 后的测试证据。 | 已合并 42e994c3 |
| pr-140.md | #140 | #103；module-01 AC-2/4/8/9 | 通过 | 通过：记录 89 项测试、环境与命令 | 通过：Agent 自检评论 7196200330（PR 上的独立记录） | 通过：熊尚华 APPROVED，作者为贾小舒 | 通过：非阻塞观察明确，无未闭合整改 | 通过 | 现场打开 PR 页面，核对 Agent 自检、人工批准与 AC 表。 | 已合并 42c3a683 |
| pr-153.md | #153 | #152；spec A0/A1/A2/A3/B1/C1 | 通过 | 通过：无 workflow，以人工逐行核对替代并注明 | 未验证（严）：仅有记录人书写的 Agent 评审章节，无独立 Agent 评论或会话记录 | 通过：卢果 APPROVED，作者为贾小舒 | 通过：3 项整改在 eb54ab8 落地并复查 | 整改 | 核对是否另有 Agent 评论/会话记录；无则维持整改。 | 已合并 0ce2e799 |
| pr-154.md | #154 | #142；module-02 AC-3、NFR-3 | 通过 | 通过：CI/测试记录存在 | 未验证（严）：仅有记录人书写的 Agent 评审章节，无独立 Agent 评论或会话记录 | 未验证：文档仍停在整改，终态依赖索引 | 整改：HollandProfileMapperSqlTest 在 main 不存在；索引第 14 条为虚构证据 | 整改 | 核对是否另有 Agent 评论/会话记录；另需核对 P1-01 与索引第 14 条撤换。 | 已合并 c1d8311b，但证据链需整改 |
| pr-155.md | #155 | #110；module-03 AC-1/2/3/5 | 通过 | 通过：边界用例 5→8，CI 全绿 | 未验证（严）：仅有记录人书写的 Agent 评审章节，无独立 Agent 评论或会话记录 | 通过：陈雪 APPROVED，作者为赵蔚 | 通过：空态区分整改后由两位评审复查 | 整改 | 核对是否另有 Agent 评论/会话记录；无则维持整改。 | 已合并 e126b1fa |
| pr-156.md | #156 | #114；module-05 AC-1/2/4/5 | 通过 | 通过：m5-test 全绿，用例 91 项 | 未验证（严）：仅有记录人书写的 Agent 评审章节，无独立 Agent 评论或会话记录 | 通过：陈雪 APPROVED，作者为卢果 | 通过：零命中记 0 分与重复目录整改后复查 | 整改 | 核对是否另有 Agent 评论/会话记录；无则维持整改。 | 已合并 7dd278a8 |
| pr-163.md | #163 | #110/#142/#114/#161；module-03、module-02、module-05 契约 | 通过 | 通过：CI 既有测试全绿，文档逐项核对 | 未验证（严）：仅有记录人书写的 Agent 评审章节，无独立 Agent 评论或会话记录 | 通过（终态）：记录为快照（陈雪 COMMENT、赵蔚待审），终态见 index.md 第 3 节已合并 5d5a79e5 | 通过：0dd83a7 整改后复查 | 整改 | 严格口径下整改；若查到赵蔚 APPROVED 事件 ID 且口径从宽，可改通过。 | 已合并 5d5a79e5 |

## 3. 疑点清单

| 序号 | 问题 / 疑点 | 涉及 AC/PR | 需要对方提供 | 现场处理方式 | 状态 |
| --- | --- | --- | --- | --- | --- |
| 1 | M4 投递模块没有实现，5 条 AC 无正式端点。 | M4-AC-1～5 | ApplicationController、状态流转规则、重复登记与异常测试。 | 现场访问 /api/v1/applications，记录实际状态码并明确列为整改。 | 必须现场解决 |
| 2 | M6 面试登记、提醒与 .ics 导出没有实现。 | M6-AC-1～9 | InterviewController、提醒调度、重试/幂等/改期证据。 | 现场确认 /api/v1/interviews 无业务实现，不将模板或骨架算通过。 | 必须现场解决 |
| 3 | M8 看板没有实现，四分区与越权异常均缺失。 | M8-AC-1～4、6～7 | DashboardController、聚合数据来源、空态与 403 证据。 | 现场抽查 dashboard 端点实际响应；确认 M8-AC-5 仍按 spec 豁免。 | 必须现场解决 |
| 4 | M7 外链可达性和失效重检端点不存在，linkStatus 为静态字段。 | M7-AC-2、M7-AC-4 | reachability 端点、3 秒超时策略、同关键词重检与来源标记证据。 | 现场确认当前控制器无该端点，并要求明确整改范围。 | 必须现场解决 |
| 5 | M5 网络中断草稿保留依赖前端业务页，当前只有骨架。 | M5-AC-6 | 前端作答页、localStorage 草稿格式与恢复录屏/测试。 | 现场确认前端业务页是否可用；不可用时记整改。 | 必须现场解决 |
| 6 | M2 意向城市与期望行业没有公开写入端点，真实链路只能得到空数组。 | M2-AC-2 | Intent 写入接口、5 条上限规则和端到端证据。 | 现场要求展示写入路径；仅注入测试数据的说明不能替代 AC。 | 必须现场解决 |
| 7 | S4 证据口径未统一：11 篇历史 PR 无 Agent 记录；另 5 篇（pr-153/154/155/156/163）只有记录人书写的「Agent 评审章节」；pr-124/125 记录止于 COMMENT；pr-163 记录与终态不符。 | pr-01/02/03/113/116/119/120/121/124/125/127/153/154/155/156/163 | 课程对 S4-3 的书面定义（是否认 Agent 辅助起草章节），或 #145 之后的独立 Agent 评审记录。 | 现场先定口径再逐篇落结论：严格口径通过 1 篇，宽松口径通过 5 篇。 | 必须现场解决 |
| 8 | pr-154 索引声称补了 HollandProfileMapperSqlTest，但 main 中不存在该类。 | pr-154；索引第 4 节第 14 条；P1-01 | 真实 SQL 测试或手工 H2 脚本证据，以及索引纠错回写。 | 现场核对 P1-01 与可执行证据，不接受仅口述「已复查」。 | 必须现场解决 |
| 9 | 演示 tag 与文档 main 不是同一 commit（远端仅有 mvp1-demo）。 | 全部现场抽查 | 明确的演示 commit 与文档 commit、tag 列表和回滚记录。 | 开场固定 266b2637（演示）与 83a9a04（文档），写入验收表即可；不列为阻塞项。 | 可会后跟踪 |
| 10 | M2-AC-8 无触发路径，已按「未实现」归口整改；若现场能构造 500 再升级。 | M2-AC-8 | 可复现的 500 SCORE_NOT_TRACEABLE 请求或集成测试。 | 现场做一次提交探测并记录实际响应；仍无法触发则维持整改。 | 可会后跟踪 |

## 4. 我方自查方法与负向证据

- 版本核对：`git ls-remote --tags` 仅返回 mvp1-demo（对象 43319a18 → commit 266b2637）；`refs/heads/main` 为 83a9a04。
- 控制器清点：main@83a9a04 的 `src/main/java` 下仅 6 个 Controller（Resume / Quiz / Profile / JobRecommendation / MockInterview / InterviewNote），无 Application / Interview / Dashboard。
- 端点清点：InterviewNoteController 只有类级 `@RequestMapping("/api/v1/interview-notes")` 与列表 `@GetMapping`，无 reachability。
- 测试检索：`src/test` 全目录 grep `isDemo` 为 0 命中；`HollandProfileMapperSqlTest` 全仓 0 命中。
- 读代码确认：MockAnswerScorer 第 87–91 行零命中直接返回 0 + PARTIAL；MockInterviewAnswerAC5Test 第 41 行只断言 `score >= 0`。

## 5. 与对方自评的差异

对方在 mvp1-acceptance.md 第 100 行汇总「可演示 29 条、未实现 22 条、不演示 3 条」；我方通过 28 条。差异来源：

| AC | 对方口径 | 我方口径 | 理由 |
| --- | --- | --- | --- |
| M2-AC-2 | 可演示（实测 200） | 整改 | 无写入端点，四项字段在真实链路恒为空；pr-121.md 已列为阻塞。 |
| M2-AC-8 | 未实现 | 整改 | 同为「未实现」，仅归口不同（原稿记未验证，已改为整改）。 |
| M3-AC-4 / M7-AC-5 | 可演示（实测） | 通过 + 现场核对 | 无测试断言 isDemo，保留现场验证条件。 |
| M5-AC-5 | 可演示（实测） | 通过 + 现场核对 | 测试未断言 score=0，需现场复跑留证。 |

## 6. 建议结论与补丁

- 建议结论：**整改（非阻塞）**，第 6 节仍只由李昕彤填写并署名。
- P0（现场确认）：M4 投递 5 条、M6 提醒 9 条、M8 看板 6 条（M8-AC-5 豁免）、M7 外链 2 条。
- P1（会后跟踪）：S4-3/S4-4 证据链、pr-154 索引第 14 条与 P1-01、M2-AC-2 写入端点、M2-AC-8 追溯 500。

## 7. 现场抽查与时间安排

- 按任务单「每模块至少 1 正常 + 1 异常」，抽查 22 条：M1 3、M2 3、M3 3、M4 2、M5 4、M6 2、M7 3、M8 2。
- 8 分钟窗口无法逐条复跑，执行方式：未实现模块各做 1 次端点探测覆盖整模块；已实现模块只复跑 M1-AC-1 / M2-AC-1 / M3-AC-3 / M5-AC-5，其余以打开测试输出截图确认。
- 「AC 需现场」统计的是「结论需现场补证」条数，与「现场抽查」列（过程动作）不是同一口径。

## 修订说明

| # | 修订点 | 原稿 | 修订后 |
| --- | --- | --- | --- |
| 1 | pr-124 | S4-4 记「陈雪 APPROVED」 | 记录原文为 COMMENT + 6 项阻塞，改「未验证」，整篇维持整改 |
| 2 | pr-125 | S4-4 记「COMMENT 视为明确合并意见=通过」 | 与 pr-113 同标准，改「未验证」；若 PR 页面有 APPROVED 事件则回改 |
| 3 | pr-163 | 直接记「陈雪、赵蔚 APPROVED」 | 标注记录为快照（陈雪 COMMENT、赵蔚待审），终态引自 index.md 第 3 节 |
| 4 | S4-3 口径 | 11 篇无 Agent 记整改，另 6 篇「Agent 章节」直接记通过 | 明确严格/宽松两套口径与对应通过数（1 / 5），会上先定后落 |
| 5 | M3-AC-4、M7-AC-5 | 通过且现场抽查=否 | 保留通过，现场抽查改为是（无 isDemo 断言） |
| 6 | M5-AC-5 | 通过且现场抽查=否 | 保留通过，现场抽查改为是（测试未断言 score=0） |
| 7 | M2-AC-8 | 未验证 | 改整改（对方自认未实现），并纳入现场探测 |
| 8 | M2-AC-2 | 只引 patch-list | 补 pr-121.md 第四节阻塞项，schema 偏差降为次要 |
| 9 | 负向判断 | 只有结论 | 补扫描方法与控制器/端点/测试检索结果 |
| 10 | 总览 | 无建议结论与补丁映射 | 补「建议结论」「P0/P1」「与对方自评差异」「预读缺口」 |
| 11 | 疑点 #9 | 必须现场解决 | 降为可会后跟踪（任务单已说明 tag 不同属正常） |
| 12 | 测试基线 | 只写 141/141 | 补 commit 83a9a04 与「原始输出待附」说明 |
