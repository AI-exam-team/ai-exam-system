package com.aiexam.modules.qbank;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 题目响应体，包含评分点明细与时间字段，供建题/激活/查询统一返回。 */
public final class QuestionResponse {

    private QuestionResponse() {
    }

    public static Map<String, Object> of(Question question, List<RubricItem> rubric) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", question.getId());
        body.put("type", question.getType().name());
        body.put("stem", question.getStem());
        body.put("referenceAnswer", question.getReferenceAnswer());
        body.put("totalScore", question.getTotalScore());
        body.put("status", question.getStatus().name());
        body.put("createdBy", question.getCreatedBy());
        body.put("createdAt", question.getCreatedAt());
        body.put("updatedAt", question.getUpdatedAt());
        body.put("rubric", rubric.stream().map(r -> Map.of(
                "id", r.getId(),
                "description", r.getDescription(),
                "score", r.getScore(),
                "order", r.getSortOrder()
        )).toList());
        return body;
    }
}
