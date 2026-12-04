package com.exam.qbank.dto.response;

import lombok.Data;

@Data
public class RubricItemResp {
    private String id;
    private String description;
    private Integer score;
    private Integer sortOrder;
}
