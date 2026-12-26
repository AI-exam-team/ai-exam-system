package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaperItemRepository extends JpaRepository<PaperItem, String> {

    List<PaperItem> findByPaperIdOrderBySortOrderAsc(String paperId);
}
