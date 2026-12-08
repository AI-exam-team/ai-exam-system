package com.aiexam.modules.qbank.dto.response;

import lombok.Data;

@Data
public class SnapshotDiffItemResp {
    private String questionId;
    private Boolean changed;
    private PaperItemResp baseline;
    private QuestionResp current;
}
