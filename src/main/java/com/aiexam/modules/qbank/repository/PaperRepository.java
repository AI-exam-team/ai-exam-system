package com.aiexam.modules.qbank.repository;

import com.exam.qbank.entity.Paper;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaperRepository extends JpaRepository<Paper,String> {
    List<Paper> findByCreatedBy(String createdBy);
}
