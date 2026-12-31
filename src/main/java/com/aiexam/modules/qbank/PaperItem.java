package com.aiexam.modules.qbank;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 试卷题目快照实体（ADR-001）。
 * 对应 paper_items 表；快照列在组卷（T5）时写入，发布后冻结。
 */
@Entity
@Table(name = "paper_items")
@Getter
@Setter
@NoArgsConstructor
public class PaperItem {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "paper_id", length = 36, nullable = false)
    private String paperId;

    @Column(name = "question_id", length = 36, nullable = false)
    private String questionId;

    @Column(name = "type_snapshot", length = 20, nullable = false)
    private String typeSnapshot;

    @Column(name = "stem_snapshot", columnDefinition = "MEDIUMTEXT", nullable = false)
    private String stemSnapshot;

    @Column(name = "reference_answer_snapshot", columnDefinition = "MEDIUMTEXT", nullable = false)
    private String referenceAnswerSnapshot;

    @Column(name = "rubric_json_snapshot", columnDefinition = "JSON", nullable = false)
    private String rubricJsonSnapshot;

    @Column(name = "total_score_snapshot", nullable = false)
    private Integer totalScoreSnapshot;

    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "sort_order")
    private Integer sortOrder;
}
