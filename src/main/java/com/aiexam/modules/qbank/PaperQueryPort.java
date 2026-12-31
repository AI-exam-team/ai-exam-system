package com.aiexam.modules.qbank;

/**
 * 试卷快照只读端口（ADR-001 / ADR-004）。
 * 从 paper_items 快照组装 PaperForExam，不回源 questions。
 */
public interface PaperQueryPort {

    PaperForExam getPaperSnapshot(String paperId);
}
