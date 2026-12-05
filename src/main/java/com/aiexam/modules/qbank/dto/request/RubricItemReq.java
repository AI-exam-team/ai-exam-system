package com.aiexam.modules.qbank.dto.request;

import java.math.BigDecimal;

public class RubricItemReq {
    private String description;
    private BigDecimal score;
    private Integer order;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Integer getOrder() {
        return order;
    }

    public void setOrder(Integer order) {
        this.order = order;
    }
}
