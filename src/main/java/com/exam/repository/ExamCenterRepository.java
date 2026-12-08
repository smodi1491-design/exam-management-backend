package com.exam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.exam.entity.ExamCenter;

/**
 * Repository for managing examination centers and room capacities.
 */
@Repository
public interface ExamCenterRepository extends JpaRepository<ExamCenter, Long> {
    Optional<ExamCenter> findByCenterCode(String centerCode);
    List<ExamCenter> findByDistrictIgnoreCaseAndActiveTrue(String district);
    List<ExamCenter> findByActiveTrue();
}
