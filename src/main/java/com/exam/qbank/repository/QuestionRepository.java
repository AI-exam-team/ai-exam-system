package com.exam.qbank.repository;

import com.exam.qbank.entity.Question;
import com.exam.qbank.entity.enums.QuestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question,String> {
    List<Question> findByCreatedByAndStatus(String createdBy, QuestionStatus status);

    //ADR‑001锁题规则：统计该题目被PUBLISHED试卷引用数量
    @Query(value = """
            select count(distinct p.id)
            from papers p
            join paper_items pi on p.id = pi.paper_id
            where p.status = 'PUBLISHED' and pi.question_id = :qId
            """,nativeQuery = true)
    long countPublishedPaperReferQuestion(@Param("qId") String qId);
}
