package com.exam.qbank.dto.response;

import com.exam.qbank.entity.enums.QuestionStatus;
import com.exam.qbank.entity.enums.QuestionType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class QuestionResp {
    private String id;
    private QuestionType type;
    private String stem;
    private String referenceAnswer;
    private Integer totalScore;
    private QuestionStatus status;
    private String createdBy;
    private LocalDateTime createdAt;
    private List<RubricItemResp> rubric;
}
