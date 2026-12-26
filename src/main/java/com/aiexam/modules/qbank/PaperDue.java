package com.aiexam.modules.qbank;

import java.time.LocalDateTime;

/**
 * 到期试卷查询只读结果（ADR-004 §2）。
 * status=PUBLISHED 且 endAt <= now 的试卷。
 */
public record PaperDue(String paperId, LocalDateTime endAt) {
}
