package com.aiexam.modules.qbank;

import java.util.List;
import java.util.Map;

/** 题目响应体，包含评分点明细，供建题/激活/查询统一返回。 */
public final class QuestionResponse {

    private QuestionResponse() {
    }

    public static Map<String, Object> of(Question question, List<RubricItem> rubric) {
        return Map.of(
                "id", question.getId(),
                "type", question.getType().name(),
                "stem", question.getStem(),
                "referenceAnswer", question.getReferenceAnswer(),
                "totalScore", question.getTotalScore(),
                "status", question.getStatus().name(),
                "createdBy", question.getCreatedBy(),
                "rubric", rubric.stream().map(r -> Map.of(
                        "id", r.getId(),
                        "description", r.getDescription(),
                        "score", r.getScore(),
                        "order", r.getSortOrder()
                )).toList()
        );
    }
}
