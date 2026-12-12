package com.aiexam.modules.qbank;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateQuestionRequest(
        @NotNull Question.QuestionType type,
        @NotBlank String stem,
        @NotBlank String referenceAnswer,
        @NotNull @Min(1) Integer totalScore,
        @NotEmpty @Valid List<RubricItemRequest> rubric
) {
    public record RubricItemRequest(
            @NotBlank String description,
            @NotNull @Min(0) Integer score
    ) {
    }
}
