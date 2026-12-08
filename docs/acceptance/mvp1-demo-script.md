# 第 6 组 MVP1 演示脚本（AI 智能考试系统）

> 依据教师第 11 周模板；本文件由被验收方填写。演示形态：纯后端 API（curl + HTTP 状态码 + 响应体）。
> 状态：截至 2026-12-04，T2 鉴权链路已实测；T3–T7 待实现后补 curl 与实测结果，未实现项不得写成"已通过"。

## 1. 演示环境

| 项 | 内容 |
| --- | --- |
| 依赖 | JDK 21（`pom.xml` target）、Maven 3.9.9、Spring Boot 4.1.3 |
| 数据库 | Docker Compose MySQL 8（宿主端口 3307）；或本机 MySQL 8 |
| 启动 | `docker compose up -d` → 设置环境变量 → `mvn spring-boot:run -Dspring-boot.run.profiles=dev` |
| 访问地址 | `http://127.0.0.1:8080` |
| 演示数据 | `docs/database/seed-full.sql`：2 道题、4 个评分点、1 张窗口内 PUBLISHED 试卷、2 个试卷题 |
| 回滚方式 | ① `docker compose down -v && docker compose up -d` 重置数据；② `git reset --hard demo-tag` 回退代码；③ 重启应用 |
| 环境变量 | `AUTH_JWT_SECRET`、`APP_BOOTSTRAP_TEACHER_*`、`APP_BOOTSTRAP_STUDENT_*`、`DB_*`；仓库不含明文密钥 |

## 2. 演示步骤

| 步骤 | 操作 | 预期结果 | 对应 AC | 证据 |
| --- | --- | --- | --- | --- |
| 0 | `docker compose ps` 等待 `healthy`；启动应用 | 容器 healthy；应用 8080 启动 | S1 | `docker compose ps` 输出 |
| 1 | 教师登录 `POST /api/v1/auth/login` | 200；返回 JWT 与 `role=TEACHER` | `module-02 AC-9` | 响应体（token 脱敏） |
| 2 | 无 token 访问 `GET /api/v1/papers/seed-paper-1`；学生访问教师接口 | 401 `UNAUTHORIZED`；403 `FORBIDDEN` | `module-02 AC-9` | 两次响应 |
| 3 | 建题：正常 / 评分点含模糊词 / 评分点分值≠总分 | 201；409 `RUBRIC_DESCRIPTION_VAGUE`；409 `RUBRIC_SCORE_MISMATCH` | `module-01 AC-1/2/3` | 三条响应（待 T3 实现） |
| 4 | 组卷保存 DRAFT（2–5 题） | 200；总分=各题汇总；快照字段完整 | `module-01 AC-4` | 响应 + 数据库查询（待 T4 实现） |
| 5 | 发布考试：正常 / 空卷 / 总分不符 / 窗口非法 | 200；409 `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` | `module-02 AC-1/8` | 四条响应（待 T5 实现） |
| 6 | 学生首次进入 / 重复进入 / 窗口外进入 / 保存草稿 | 首次建卷 200；重复进入返回同一 `answerSheetId`；窗口外 403 `EXAM_NOT_STARTED` / `EXAM_CLOSED`；草稿保存 200 | `module-02 AC-2/3/7` | 响应 + 数据库查询（待 T6 实现） |
| 7 | 手动交卷 / 重复交卷 / 交卷后保存草稿 | 200 置 `SUBMITTED`；409 `EXAM_ALREADY_SUBMITTED`；保存草稿 409 | `module-02 AC-4/6` | 三条响应（待 T7 实现） |
| 8 | 可选：AI 初评 / 复核 / 发布成绩 / 学生查分 | 按 `module-03` AC | `module-03 AC-1~14` | 待定；未实现则记"未验证" |

## 3. 已实测的 T2 鉴权命令（可直接使用）

```bash
BASE=http://127.0.0.1:8080
# 教师登录（口令通过环境变量传入，不写入仓库）
curl -s -X POST "$BASE/api/v1/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"username\":\"$TEACHER_USERNAME\",\"password\":\"$TEACHER_PASSWORD\"}"

# 无 token：预期 401 UNAUTHORIZED
curl -s -w '\nHTTP:%{http_code}\n' "$BASE/api/v1/papers/seed-paper-1"

# 携带 JWT：预期 200
curl -s -w '\nHTTP:%{http_code}\n' \
  -H "Authorization: Bearer $TEACHER_TOKEN" \
  "$BASE/api/v1/papers/seed-paper-1"
```

## 4. 未覆盖说明

- T3–T7 的 curl、状态码与响应体在实现完成后补入本表；演示当天只演示已实测通过的步骤。
- `module-02 AC-5`（到点自动交卷）、`AC-10/11`（前端重试、交卷不丢答案）无法用纯后端演示，记"未验证/说明"。
- `module-03` 未实现时全部记"未验证"，进入补丁清单。
