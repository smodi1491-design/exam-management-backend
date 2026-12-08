package com.exam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.exam.entity.ExamNotification;

/**
 * Repository for recruitment and examination notifications.
 */
@Repository
public interface ExamNotificationRepository extends JpaRepository<ExamNotification, Long> {
    Optional<ExamNotification> findByAdvertisementNo(String advertisementNo);
    List<ExamNotification> findByActiveTrueOrderByCreatedAtDesc();
}
