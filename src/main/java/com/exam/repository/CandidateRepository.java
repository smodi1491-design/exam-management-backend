package com.exam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.exam.entity.Candidate;

@Repository
public interface CandidateRepository
        extends JpaRepository<Candidate, String>,
                JpaSpecificationExecutor<Candidate> {

    @Query("SELECT c FROM Candidate c WHERE c.hallTicketNo = :query OR c.rollNumber = :query")
    Optional<Candidate> findByHallTicketOrRollNumber(@Param("query") String query);

    Optional<Candidate> findByHallTicketNo(String hallTicketNo);
    Optional<Candidate> findByRollNumber(String rollNumber);
    Optional<Candidate> findByEmail(String email);
    Optional<Candidate> findByMobile(String mobile);
    Optional<Candidate> findByApplicationNumber(String applicationNumber);
    List<Candidate> findByCourse(String course);
    Page<Candidate> findByCourse(String course, Pageable pageable);
    List<Candidate> findByExamCenter(String examCenter);

    List<Candidate> findByApplicationStatus(String applicationStatus);
    List<Candidate> findByPaymentStatus(String paymentStatus);
    List<Candidate> findByDistrictIgnoreCase(String district);
    long countByApplicationStatus(String applicationStatus);

    @Query("SELECT DISTINCT c.district FROM Candidate c WHERE c.district IS NOT NULL AND c.district <> ''")
    List<String> findDistinctDistricts();
}