package com.exam.qbank.repository;

import com.exam.qbank.entity.RubricItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RubricItemRepository extends JpaRepository<RubricItem,String> {
}
