package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PaperRepository extends JpaRepository<Paper, String> {

    List<Paper> findByStatusAndEndAtLessThanEqual(Paper.PaperStatus status, LocalDateTime now);

    /**
     * 条件更新发布：仅当当前状态为 DRAFT 时迁移到 PUBLISHED 并写入窗口字段（AC-B3 条件更新口径）。
     * @return 受影响行数（0 表示非 DRAFT，即重复发布/并发冲突）
     */
    @Modifying
    @Query("UPDATE Paper p SET p.status = com.aiexam.modules.qbank.Paper$PaperStatus.PUBLISHED, "
            + "p.startAt = :startAt, p.endAt = :endAt, p.publishedAt = :publishedAt "
            + "WHERE p.id = :paperId AND p.status = com.aiexam.modules.qbank.Paper$PaperStatus.DRAFT")
    int publishIfDraft(@Param("paperId") String paperId,
                       @Param("startAt") LocalDateTime startAt,
                       @Param("endAt") LocalDateTime endAt,
                       @Param("publishedAt") LocalDateTime publishedAt);

    /**
     * 条件更新关闭：仅当当前状态为 PUBLISHED 时迁移到 CLOSED（AC-B3 条件更新口径）。
     * @return 受影响行数（0 表示非 PUBLISHED：已 CLOSED 幂等、或 DRAFT、或不存在）
     */
    @Modifying
    @Query("UPDATE Paper p SET p.status = com.aiexam.modules.qbank.Paper$PaperStatus.CLOSED "
            + "WHERE p.id = :paperId AND p.status = com.aiexam.modules.qbank.Paper$PaperStatus.PUBLISHED")
    int closeIfPublished(@Param("paperId") String paperId);
}
