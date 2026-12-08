package com.exam.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.exam.entity.Candidate;
import com.exam.entity.PaymentTransaction;
import com.exam.exception.ResourceNotFoundException;
import com.exam.repository.CandidateRepository;
import com.exam.repository.PaymentTransactionRepository;

/**
 * Handles candidate fee payment orders, confirmation, receipts, and admin verification.
 */
@Service
public class PaymentService {

    private static final double DEFAULT_FEE_INR = 100.0;
    private static final Set<String> ADMIN_VERIFY_STATUSES = Set.of("VERIFIED", "PAID", "FAILED");

    private final PaymentTransactionRepository paymentRepository;
    private final CandidateRepository candidateRepository;

    public PaymentService(
            PaymentTransactionRepository paymentRepository,
            CandidateRepository candidateRepository) {
        this.paymentRepository = paymentRepository;
        this.candidateRepository = candidateRepository;
    }

    /**
     * Creates a fee payment order for an applicant.
     */
    @Transactional
    public PaymentTransaction createOrder(String applicationIdentifier, Double requestedAmount, String paymentMethod) {
        Candidate candidate = findCandidate(applicationIdentifier);
        double amount = (requestedAmount != null && requestedAmount > 0) ? requestedAmount : DEFAULT_FEE_INR;

        PaymentTransaction tx = new PaymentTransaction();
        tx.setTransactionRef("TXN" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        tx.setOrderId("ORD" + System.currentTimeMillis());
        tx.setCandidateId(candidate.getCandidateId());
        tx.setApplicationNumber(candidate.getApplicationNumber());
        tx.setCandidateEmail(candidate.getEmail());
        tx.setAmount(amount);
        tx.setCurrency("INR");
        tx.setStatus("CREATED");
        tx.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod.trim() : "UPI");

        return paymentRepository.save(tx);
    }

    /**
     * Confirms a fee payment and updates the candidate's paymentStatus to PAID.
     */
    @Transactional
    public PaymentTransaction confirmPayment(String transactionRef, String paymentId, String paymentMethod) {
        PaymentTransaction tx = paymentRepository.findByTransactionRef(transactionRef.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Payment transaction not found: " + transactionRef));

        tx.setStatus("PAID");
        tx.setPaymentId(paymentId != null && !paymentId.isBlank()
                ? paymentId.trim()
                : "PAY" + System.currentTimeMillis());
        if (paymentMethod != null && !paymentMethod.isBlank()) {
            tx.setPaymentMethod(paymentMethod.trim());
        }
        PaymentTransaction saved = paymentRepository.save(tx);

        syncCandidatePaymentStatus(saved.getCandidateId(), saved.getApplicationNumber(), "PAID");
        return saved;
    }

    /**
     * Returns the latest payment transaction for an application number or candidate ID.
     */
    public Optional<PaymentTransaction> getLatestReceipt(String identifier) {
        List<PaymentTransaction> list = paymentRepository.findByApplicationNumber(identifier.trim());
        if (list.isEmpty()) {
            Candidate c = candidateRepository.findById(identifier.trim()).orElse(null);
            if (c != null && c.getApplicationNumber() != null) {
                list = paymentRepository.findByApplicationNumber(c.getApplicationNumber());
            }
        }
        if (list.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(list.get(list.size() - 1));
    }

    /**
     * Lists payment transactions for Admin review.
     */
    public List<PaymentTransaction> listTransactions(String status) {
        if (status != null && !status.isBlank()) {
            return paymentRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase());
        }
        return paymentRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * Allows Admin to mark a payment transaction as VERIFIED or FAILED and sync candidate status.
     */
    @Transactional
    public PaymentTransaction verifyPaymentByAdmin(Long txId, String status, String verifiedBy) {
        String normalized = status != null ? status.trim().toUpperCase() : "";
        if (!ADMIN_VERIFY_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid payment status. Allowed: " + ADMIN_VERIFY_STATUSES);
        }

        PaymentTransaction tx = paymentRepository.findById(txId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment transaction not found: " + txId));

        tx.setStatus(normalized);
        tx.setVerifiedBy(verifiedBy != null && !verifiedBy.isBlank() ? verifiedBy : "admin");
        PaymentTransaction saved = paymentRepository.save(tx);

        String candidatePayStatus = "FAILED".equals(normalized) ? "FAILED" : "PAID";
        syncCandidatePaymentStatus(saved.getCandidateId(), saved.getApplicationNumber(), candidatePayStatus);
        return saved;
    }

    private void syncCandidatePaymentStatus(String candidateId, String applicationNumber, String paymentStatus) {
        Candidate candidate = null;
        if (candidateId != null && !candidateId.isBlank()) {
            candidate = candidateRepository.findById(candidateId).orElse(null);
        }
        if (candidate == null && applicationNumber != null && !applicationNumber.isBlank()) {
            candidate = candidateRepository.findByApplicationNumber(applicationNumber).orElse(null);
        }
        if (candidate != null) {
            candidate.setPaymentStatus(paymentStatus);
            candidateRepository.save(candidate);
        }
    }

    private Candidate findCandidate(String identifier) {
        String clean = identifier != null ? identifier.trim() : "";
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Application Number or Candidate ID is required");
        }
        return candidateRepository.findByApplicationNumber(clean)
                .or(() -> candidateRepository.findById(clean))
                .or(() -> candidateRepository.findByEmail(clean.toLowerCase()))
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found for: " + clean));
    }
}
