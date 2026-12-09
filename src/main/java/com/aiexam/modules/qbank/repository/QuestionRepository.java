package com.aiexam.modules.qbank.repository;

import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository // 👈 删除了 @Profile，让测试环境也能加载
public interface QuestionRepository extends JpaRepository<Question, String> {

    // 修复越权：加上 created_by，从数据库层面防止跨用户激活
    @Modifying
    @Query(value = "UPDATE Question q SET q.status = :newStatus, q.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE q.id = :id AND q.status = com.aiexam.modules.qbank.entity.enums.QuestionStatus.DRAFT AND q.createdBy = :teacherId")
    int updateStatusIfDraft(@Param("id") String id, @Param("newStatus") QuestionStatus newStatus, @Param("teacherId") String teacherId);

    // 新增：锁题规则，查询是否被已发布试卷引用
    @Query(value = "SELECT COUNT(*) FROM paper_items pi JOIN papers p ON pi.paper_id = p.id WHERE pi.question_id = :questionId AND p.status = 'PUBLISHED'", nativeQuery = true)
    int countPublishedPaperReferQuestion(@Param("questionId") String questionId);
}
