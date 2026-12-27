package com.university.placement.application.repository;

import com.university.placement.application.entity.TechnicalResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TechnicalResultRepository extends JpaRepository<TechnicalResult, Long> {
    List<TechnicalResult> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);
}
