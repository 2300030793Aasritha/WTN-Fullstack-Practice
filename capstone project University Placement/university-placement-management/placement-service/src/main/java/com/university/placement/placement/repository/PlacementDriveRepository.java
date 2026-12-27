package com.university.placement.placement.repository;

import com.university.placement.placement.entity.PlacementDrive;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlacementDriveRepository extends JpaRepository<PlacementDrive, Long> {
    List<PlacementDrive> findByCompanyId(Long companyId);
    long countByStatusIgnoreCase(String status);
}
