package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface RubricItemRepository extends JpaRepository<RubricItem, String> {

    List<RubricItem> findByQuestionIdOrderBySortOrderAsc(String questionId);

    List<RubricItem> findByQuestionIdInOrderBySortOrderAsc(Collection<String> questionIds);
}
