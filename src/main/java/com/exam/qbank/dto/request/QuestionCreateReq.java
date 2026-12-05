package com.aiexam.modules.qbank.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public class QuestionCreateReq {
    @NotBlank
    private String title;
    private String content;
    @Positive
    private BigDecimal totalScore;
    private String type;
    private Integer order;
    private List<RubricItemReq> rubrics;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore) {
        this.totalScore = totalScore;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getOrder() {
        return order;
    }

    public void setOrder(Integer order) {
        this.order = order;
    }

    public List<RubricItemReq> getRubrics() {
        return rubrics;
    }

    public void setRubrics(List<RubricItemReq> rubrics) {
        this.rubrics = rubrics;
    }
}
