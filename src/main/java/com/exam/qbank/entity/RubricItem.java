package com.exam.qbank.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.GenericGenerator;

@Data
@Entity
@Table(name = "rubrics")
public class RubricItem {
    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(length = 36, updatable = false, nullable = false)
    private String id;

    @Column(length = 36, nullable = false)
    private String questionId;

    @Column(columnDefinition = "TEXT NOT NULL", nullable = false)
    private String description;

    @Column(nullable = false)
    private Integer score;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
