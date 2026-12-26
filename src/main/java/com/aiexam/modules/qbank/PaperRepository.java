package com.aiexam.modules.qbank;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface PaperRepository extends JpaRepository<Paper, String> {

    List<Paper> findByStatusAndEndAtLessThanEqual(Paper.PaperStatus status, LocalDateTime now);
}
