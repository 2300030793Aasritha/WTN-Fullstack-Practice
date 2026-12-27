package com.university.placement.application.repository;

import com.university.placement.application.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByApplicationIdOrderByScheduledAtAsc(Long applicationId);
    List<Interview> findAllByOrderByScheduledAtAsc();
}
