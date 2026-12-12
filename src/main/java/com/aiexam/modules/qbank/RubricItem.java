package com.aiexam.modules.qbank;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "rubrics")
@Getter
@Setter
@NoArgsConstructor
public class RubricItem {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "question_id", length = 36, nullable = false)
    private String questionId;

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
