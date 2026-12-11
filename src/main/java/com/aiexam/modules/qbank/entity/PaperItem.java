package com.aiexam.modules.qbank.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "paper_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"paper_id","question_id"}))
public class PaperItem {
    @Id
    @UuidGenerator
    @Column(length = 36, updatable = false, nullable = false)
    private String id;

    // 修复：补全多对一关联
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paper_id", nullable = false)
    private Paper paper;

    @Column(name = "question_id", length = 36, nullable = false)
    private String questionId;

    @Column(nullable = false) // 修复：加非空约束
    private Integer sortOrder;
    
    @Column(nullable = false) // 修复：加非空约束
    private Integer score;

    @Column(length = 32, nullable = false)
    private String typeSnapshot;

    @Column(columnDefinition = "MEDIUMTEXT NOT NULL", nullable = false)
    private String stemSnapshot;

    @Column(columnDefinition = "MEDIUMTEXT NOT NULL", nullable = false)
    private String referenceAnswerSnapshot;

    @Column(columnDefinition = "JSON NOT NULL", nullable = false)
    private String rubricJsonSnapshot;

    @Column(nullable = false) // 修复：加非空约束
    private Integer totalScoreSnapshot;

    // 补充 Getter/Setter
    public String getId() { return id; } public void setId(String id) { this.id = id; }
    public Paper getPaper() { return paper; } public void setPaper(Paper paper) { this.paper = paper; }
    public String getQuestionId() { return questionId; } public void setQuestionId(String questionId) { this.questionId = questionId; }
    public Integer getSortOrder() { return sortOrder; } public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getScore() { return score; } public void setScore(Integer score) { this.score = score; }
    public String getTypeSnapshot() { return typeSnapshot; } public void setTypeSnapshot(String typeSnapshot) { this.typeSnapshot = typeSnapshot; }
    public String getStemSnapshot() { return stemSnapshot; } public void setStemSnapshot(String stemSnapshot) { this.stemSnapshot = stemSnapshot; }
    public String getReferenceAnswerSnapshot() { return referenceAnswerSnapshot; } public void setReferenceAnswerSnapshot(String referenceAnswerSnapshot) { this.referenceAnswerSnapshot = referenceAnswerSnapshot; }
    public String getRubricJsonSnapshot() { return rubricJsonSnapshot; } public void setRubricJsonSnapshot(String rubricJsonSnapshot) { this.rubricJsonSnapshot = rubricJsonSnapshot; }
    public Integer getTotalScoreSnapshot() { return totalScoreSnapshot; } public void setTotalScoreSnapshot(Integer totalScoreSnapshot) { this.totalScoreSnapshot = totalScoreSnapshot; }
}
