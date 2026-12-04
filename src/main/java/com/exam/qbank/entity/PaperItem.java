package com.exam.qbank.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.GenericGenerator;

@Data
@Entity
@Table(name = "paper_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"paper_id","question_id"}))
public class PaperItem {
    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(length = 36, updatable = false, nullable = false)
    private String id;

    @Column(length = 36, nullable = false)
    private String paperId;

    @Column(length = 36, nullable = false)
    private String questionId;

    private Integer sortOrder;
    private Integer score;

    //==== ADR‑001 B1基线快照列，组卷POST /papers时深拷贝写入 ====
    @Column(length = 32, nullable = false)
    private String typeSnapshot;

    @Column(columnDefinition = "MEDIUMTEXT NOT NULL", nullable = false)
    private String stemSnapshot;

    @Column(columnDefinition = "MEDIUMTEXT NOT NULL", nullable = false)
    private String referenceAnswerSnapshot;

    @Column(columnDefinition = "JSON NOT NULL", nullable = false)
    private String rubricJsonSnapshot;

    private Integer totalScoreSnapshot;
}
