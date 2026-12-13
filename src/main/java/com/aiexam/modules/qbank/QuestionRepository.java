package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, String> {

    List<Question> findByCreatedBy(String createdBy);

    /**
     * 条件更新激活：仅当 DRAFT 且本人创建时才置为 ACTIVE（ADR-005 §5 避免先查后写）。
     * 返回受影响行数：1=成功；0=不存在/非本人/非 DRAFT，需再查区分错误码。
     */
    @Modifying
    @Query("UPDATE Question q SET q.status = com.aiexam.modules.qbank.Question.QuestionStatus.ACTIVE " +
            "WHERE q.id = :id AND q.status = com.aiexam.modules.qbank.Question.QuestionStatus.DRAFT " +
            "AND q.createdBy = :createdBy")
    int activateIfDraft(@Param("id") String id, @Param("createdBy") String createdBy);
}
