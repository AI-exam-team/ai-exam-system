package com.exam.qbank.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class QuestionCreateReq {
    @NotBlank(message = "type不能为空")
    private String type;

    @NotBlank(message = "stem不能为空")
    private String stem;

    @NotBlank(message = "referenceAnswer不能为空")
    private String referenceAnswer;

    @NotNull(message = "totalScore不能为空")
    private Integer totalScore;

    @NotEmpty(message = "rubric至少要有1条评分点")
    private List<RubricItemReq> rubric;

    @Data
    public static class RubricItemReq {
        @NotBlank(message = "description不能为空")
        private String description;
        @NotNull(message = "score不能为空")
        private Integer score;
        @NotNull(message = "sortOrder不能为空")
        private Integer sortOrder;
    }
}
