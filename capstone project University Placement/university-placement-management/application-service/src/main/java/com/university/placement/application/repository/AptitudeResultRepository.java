package com.university.placement.application.repository;

import com.university.placement.application.entity.AptitudeResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AptitudeResultRepository extends JpaRepository<AptitudeResult, Long> {
    Optional<AptitudeResult> findByApplicationId(Long applicationId);
}
