package com.aiexam.modules.qbank.dto.response;

import lombok.Data;

@Data
public class PaperItemResp {
    private String questionId;
    private Integer sortOrder;
    private Integer score;
    //ADR‑001快照全部字段
    private String typeSnapshot;
    private String stemSnapshot;
    private String referenceAnswerSnapshot;
    private String rubricJsonSnapshot;
    private Integer totalScoreSnapshot;
}
