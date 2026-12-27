package com.university.placement.application.repository;

import com.university.placement.application.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByStudentIdAndDriveId(Long studentId, Long driveId);
    boolean existsByStudentIdAndDriveId(Long studentId, Long driveId);
    List<Application> findByStudentIdOrderByAppliedAtDesc(Long studentId);
    List<Application> findByDriveIdOrderByAppliedAtDesc(Long driveId);
    List<Application> findByCompanyIdOrderByAppliedAtDesc(Long companyId);
}
