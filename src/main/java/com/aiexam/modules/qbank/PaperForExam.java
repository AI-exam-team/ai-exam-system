package com.aiexam.modules.qbank;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 跨模块只读 DTO（ADR-004 §3）。
 * 由 paper_items 快照组装，不回源 questions。
 * 注意：createdBy 仅进程内使用，不得返回学生端。
 */
@Getter
@AllArgsConstructor
public class PaperForExam {

    private final String paperId;
    private final String title;
    private final Integer totalScore;
    private final String status;
    private final LocalDateTime startAt;
    private final LocalDateTime endAt;
    private final LocalDateTime publishedAt;
    private final String createdBy;
    private final List<Item> items;

    @Getter
    @AllArgsConstructor
    public static class Item {
        private final String questionId;
        private final Integer order;
        private final Integer score;
        private final String type;
        private final String stem;
    }
}
