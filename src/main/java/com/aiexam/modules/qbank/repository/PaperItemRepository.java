package com.aiexam.modules.qbank.repository;

import com.exam.qbank.entity.PaperItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaperItemRepository extends JpaRepository<PaperItem,String> {
    List<PaperItem> findByPaperId(String paperId);
}
