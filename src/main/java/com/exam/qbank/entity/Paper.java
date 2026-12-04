package com.exam.qbank.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.GenericGenerator;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Entity
@Table(name = "papers")
public class Paper {
    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(length = 36, updatable = false, nullable = false)
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private Integer totalScore;

    @Column(nullable = false)
    private String status;

    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime publishedAt;

    @Column(length = 36, nullable = false)
    private String createdBy;

    @OneToMany(mappedBy = "paperId", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PaperItem> items;

    @PrePersist
    public void prePersist(){
        if(this.status == null){
            this.status = "DRAFT";
        }
    }
}
