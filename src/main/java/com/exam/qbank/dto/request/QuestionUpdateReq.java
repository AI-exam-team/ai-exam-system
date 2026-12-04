package com.exam.qbank.dto.request;

import lombok.Data;
import java.util.List;

@Data
public class QuestionUpdateReq {
    private String type;
    private String stem;
    private String referenceAnswer;
    private Integer totalScore;
    private List<QuestionCreateReq.RubricItemReq> rubric;
}
