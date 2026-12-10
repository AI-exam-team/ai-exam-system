package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RubricItemRepository extends JpaRepository<RubricItem, String> {

    List<RubricItem> findByQuestionIdOrderBySortOrderAsc(String questionId);
}
