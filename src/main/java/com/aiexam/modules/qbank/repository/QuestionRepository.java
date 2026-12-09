package com.aiexam.modules.qbank.repository;

import com.aiexam.modules.qbank.entity.Question;
import com.aiexam.modules.qbank.entity.enums.QuestionStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
@Profile({"dev", "demo"})
public interface QuestionRepository extends JpaRepository<Question, String> {

    @Modifying
    @Query(value = "UPDATE Question q SET q.status = :newStatus, q.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE q.id = :id AND q.status = com.aiexam.modules.qbank.entity.enums.QuestionStatus.DRAFT")
    int updateStatusIfDraft(@Param("id") String id, @Param("newStatus") QuestionStatus newStatus);
}
