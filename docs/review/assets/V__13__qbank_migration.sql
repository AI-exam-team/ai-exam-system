SET NAMES utf8mb4;
-- M-1：paper_items 快照一致性校验（5 个快照列已在 schema.sql 落地，本次只校验，不 DDL 改表）
SELECT COUNT(*) AS missing_snapshot_rows
FROM paper_items
WHERE type_snapshot IS NULL
   OR stem_snapshot IS NULL
   OR reference_answer_snapshot IS NULL
   OR rubric_json_snapshot IS NULL
   OR total_score_snapshot IS NULL;

-- M-3：无新增字段（确认 paper_items 已有 5 快照列 + score + sort_order）
DESC paper_items;
