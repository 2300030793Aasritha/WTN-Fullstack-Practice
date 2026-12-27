package com.university.placement.student.repository;

import com.university.placement.student.entity.AcademicDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicDetailRepository extends JpaRepository<AcademicDetail, Long> {
    List<AcademicDetail> findByStudentIdOrderBySemesterAsc(Long studentId);
    Optional<AcademicDetail> findByStudentIdAndSemester(Long studentId, Integer semester);
}
