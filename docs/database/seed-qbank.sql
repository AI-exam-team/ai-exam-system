-- 第 11 周 P0 演示种子：题库最小数据（可重复执行，不覆盖人工修改）
-- 说明：教师账号 ID 与 T2 内存账号保持一致（t-1 / s-1），
-- 真实账号仍由 APP_BOOTSTRAP_* 环境变量初始化，本脚本只写业务数据。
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
