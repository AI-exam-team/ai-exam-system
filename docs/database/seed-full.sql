-- 第 11 周 P0 演示种子：题库 + 一张已发布试卷（可重复执行）
-- 适用场景：T6/T7 演示前需要一份窗口内、已 PUBLISHED 的试卷。
-- 每次执行会刷新演示窗口（start_at = now-1h，end_at = now+2h），便于重复演示。
USE exam_system;
SET NAMES utf8mb4;

INSERT IGNORE INTO questions
    (id, type, stem, reference_answer, total_score, status, created_by)
VALUES
    ('seed-q-1', 'SHORT_ANSWER', '简述 MVC 中 Controller 的职责。',
     '接收请求、参数校验、调用服务层、返回响应；不承载业务规则。', 10, 'ACTIVE', 't-1'),
    ('seed-q-2', 'ESSAY', '论述接口幂等的意义，并给出一种实现方式。',
     '幂等保证重复请求不产生额外副作用；可用唯一约束加条件更新实现。', 20, 'ACTIVE', 't-1');

INSERT IGNORE INTO rubrics (id, question_id, description, score, sort_order)
VALUES
    ('seed-r-1', 'seed-q-1', '答出接收请求与参数校验', 6, 1),
    ('seed-r-2', 'seed-q-1', '答出不承载业务规则', 4, 2),
    ('seed-r-3', 'seed-q-2', '答出幂等的定义与意义', 10, 1),
    ('seed-r-4', 'seed-q-2', '答出一种可落地的实现方式', 10, 2);

INSERT INTO papers
    (id, title, status, total_score, start_at, end_at, published_at, created_by)
VALUES
    ('seed-paper-1', 'MVP1 演示试卷（已发布）', 'PUBLISHED', 30,
     NOW() - INTERVAL 1 HOUR, NOW() + INTERVAL 2 HOUR, NOW(), 't-1') AS new
ON DUPLICATE KEY UPDATE
    title = new.title,
    status = new.status,
    total_score = new.total_score,
    start_at = new.start_at,
    end_at = new.end_at,
    published_at = new.published_at,
    created_by = new.created_by;

INSERT INTO paper_items
    (id, paper_id, question_id, type_snapshot, stem_snapshot, reference_answer_snapshot,
     rubric_json_snapshot, total_score_snapshot, score, sort_order)
VALUES
    ('seed-pi-1', 'seed-paper-1', 'seed-q-1', 'SHORT_ANSWER',
     '简述 MVC 中 Controller 的职责。',
     '接收请求、参数校验、调用服务层、返回响应；不承载业务规则。',
     JSON_ARRAY(
         JSON_OBJECT('rubricItemId', 'seed-r-1', 'description', '答出接收请求与参数校验', 'score', 6, 'order', 1),
         JSON_OBJECT('rubricItemId', 'seed-r-2', 'description', '答出不承载业务规则', 'score', 4, 'order', 2)
     ), 10, 10, 1),
    ('seed-pi-2', 'seed-paper-1', 'seed-q-2', 'ESSAY',
     '论述接口幂等的意义，并给出一种实现方式。',
     '幂等保证重复请求不产生额外副作用；可用唯一约束加条件更新实现。',
     JSON_ARRAY(
         JSON_OBJECT('rubricItemId', 'seed-r-3', 'description', '答出幂等的定义与意义', 'score', 10, 'order', 1),
         JSON_OBJECT('rubricItemId', 'seed-r-4', 'description', '答出一种可落地的实现方式', 'score', 10, 'order', 2)
     ), 20, 20, 2) AS new
ON DUPLICATE KEY UPDATE
    type_snapshot = new.type_snapshot,
    stem_snapshot = new.stem_snapshot,
    reference_answer_snapshot = new.reference_answer_snapshot,
    rubric_json_snapshot = new.rubric_json_snapshot,
    total_score_snapshot = new.total_score_snapshot,
    score = new.score,
    sort_order = new.sort_order;
