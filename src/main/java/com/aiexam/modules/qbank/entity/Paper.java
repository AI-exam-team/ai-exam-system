package com.aiexam.modules.qbank.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "papers")
public class Paper {
    @Id
    @UuidGenerator // 修复：替换 GenericGenerator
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

    // 修复：mappedBy 指向 PaperItem 的 paper 属性
    @OneToMany(mappedBy = "paper", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PaperItem> items;

    @PrePersist
    public void prePersist(){
        if(this.status == null){
            this.status = "DRAFT";
        }
    }
    
    // 补充 Getter/Setter (或者用 @Data)
    public String getId() { return id; } public void setId(String id) { this.id = id; }
    public String getTitle() { return title; } public void setTitle(String title) { this.title = title; }
    public Integer getTotalScore() { return totalScore; } public void setTotalScore(Integer totalScore) { this.totalScore = totalScore; }
    public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
    public String getCreatedBy() { return createdBy; } public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public List<PaperItem> getItems() { return items; } public void setItems(List<PaperItem> items) { this.items = items; }
}
