package com.aiexam.modules.qbank;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 到期试卷查询只读端口（ADR-004 §2）。
 * 返回 status=PUBLISHED 且 endAt <= now 的试卷（含零答卷试卷）。
 */
public interface PaperDueQueryPort {

    List<PaperDue> findDuePapers(LocalDateTime now);
}
