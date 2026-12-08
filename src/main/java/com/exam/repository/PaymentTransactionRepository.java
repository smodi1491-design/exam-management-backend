package com.exam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.exam.entity.PaymentTransaction;

/**
 * Repository for tracking candidate fee payment transactions.
 */
@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByTransactionRef(String transactionRef);
    Optional<PaymentTransaction> findByOrderId(String orderId);
    List<PaymentTransaction> findByApplicationNumber(String applicationNumber);
    List<PaymentTransaction> findByCandidateEmailOrderByCreatedAtDesc(String candidateEmail);
    List<PaymentTransaction> findByStatus(String status);
    List<PaymentTransaction> findAllByOrderByCreatedAtDesc();
    List<PaymentTransaction> findByStatusOrderByCreatedAtDesc(String status);
}
