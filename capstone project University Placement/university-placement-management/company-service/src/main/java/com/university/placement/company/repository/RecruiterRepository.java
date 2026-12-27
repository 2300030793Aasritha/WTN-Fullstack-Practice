package com.university.placement.company.repository;

import com.university.placement.company.entity.Recruiter;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RecruiterRepository extends JpaRepository<Recruiter, Long> {
    Optional<Recruiter> findByUserId(Long userId);
    List<Recruiter> findByCompanyId(Long companyId);
    boolean existsByUserId(Long userId);
}
