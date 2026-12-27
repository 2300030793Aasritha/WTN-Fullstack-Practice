package com.university.placement.student.repository;

import com.university.placement.student.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);
    boolean existsByUserId(Long userId);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
    long countByPlacedTrue();
}
