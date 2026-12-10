package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, String> {

    List<Question> findByCreatedBy(String createdBy);
}
