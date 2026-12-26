package com.aiexam.modules.qbank;

import java.time.LocalDateTime;

/**
 * Paper 生命周期受控命令端口（ADR-004 §1）。
 * 由 qbank 实现、exam 调用；exam 不得直接写 papers 表。
 */
public interface PaperLifecyclePort {

    /**
     * 发布考试：DRAFT -> PUBLISHED。
     * 校验链（按序）：createdBy==teacherId -> status==DRAFT -> items 非空
     * -> totalScore==Σscore -> startAt<endAt 且 endAt 未过期 -> 写入状态与窗口。
     */
    PaperForExam markPublished(String paperId, String teacherId,
                               LocalDateTime startAt,
                               LocalDateTime endAt,
                               LocalDateTime publishedAt);

    /**
     * 关闭考试：PUBLISHED -> CLOSED；已是 CLOSED 时幂等成功。
     */
    void markClosed(String paperId);
}
