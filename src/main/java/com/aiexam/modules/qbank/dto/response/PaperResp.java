package com.aiexam.modules.qbank.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PaperResp {
    private String id;
    private String title;
    private String status;
    private Integer totalScore;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime publishedAt;
    private String createdBy;
    private List<PaperItemResp> items;
}
