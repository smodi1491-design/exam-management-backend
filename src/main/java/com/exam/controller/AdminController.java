package com.exam.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.exam.entity.Candidate;
import com.exam.entity.ExamCenter;
import com.exam.entity.ExamNotification;
import com.exam.entity.PaymentTransaction;
import com.exam.service.AdminWorkflowService;
import com.exam.service.PaymentService;

/**
 * REST endpoints for Admin Portal management, verification, allocation,
 * roll number generation, payments, and district/summary reporting.
 */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminWorkflowService adminWorkflowService;
    private final PaymentService paymentService;

    public AdminController(AdminWorkflowService adminWorkflowService, PaymentService paymentService) {
        this.adminWorkflowService = adminWorkflowService;
        this.paymentService = paymentService;
    }

    @GetMapping("/candidates")
    public ResponseEntity<List<Candidate>> getCandidates(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(adminWorkflowService.listCandidates(status, district, paymentStatus, search));
    }

    @PutMapping("/candidates/{id}/verify")
    public ResponseEntity<?> verifyCandidate(
            @PathVariable String id,
            @RequestBody Map<String, String> payload) {
        try {
            Candidate updated = adminWorkflowService.verifyCandidate(
                    id,
                    payload.get("status"),
                    payload.get("remarks"));
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "candidate", updated,
                    "message", "Candidate status updated to " + updated.getApplicationStatus()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/centers")
    public ResponseEntity<List<ExamCenter>> listCenters() {
        return ResponseEntity.ok(adminWorkflowService.listCenters());
    }

    @PostMapping("/centers")
    public ResponseEntity<?> createCenter(@RequestBody ExamCenter center) {
        try {
            return ResponseEntity.ok(adminWorkflowService.saveCenter(center));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/allocate-center")
    public ResponseEntity<?> allocateCenter(@RequestBody AllocateCenterRequest request) {
        try {
            List<Candidate> updated = adminWorkflowService.allocateCenter(
                    request.candidateIds(),
                    request.centerId(),
                    request.roomNumber(),
                    request.examDate(),
                    request.examTime(),
                    request.reportingDate(),
                    request.reportingTime(),
                    request.gateClosingTime(),
                    request.examShift());
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "updatedCount", updated.size(),
                    "candidates", updated));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/generate-rolls")
    public ResponseEntity<?> generateRollNumbers(@RequestBody GenerateRollsRequest request) {
        List<Candidate> updated = adminWorkflowService.generateRollNumbers(
                request != null ? request.prefix() : null,
                request != null ? request.candidateIds() : null);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "generatedCount", updated.size(),
                "candidates", updated));
    }

    @GetMapping("/reports/summary")
    public ResponseEntity<Map<String, Object>> getSummaryReport() {
        return ResponseEntity.ok(adminWorkflowService.getSummaryReport());
    }

    @GetMapping("/reports/districts")
    public ResponseEntity<List<Map<String, Object>>> getDistrictReport() {
        return ResponseEntity.ok(adminWorkflowService.getDistrictWiseReport());
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<ExamNotification>> listNotifications() {
        return ResponseEntity.ok(adminWorkflowService.listNotifications(false));
    }

    @PostMapping("/notifications")
    public ResponseEntity<?> createNotification(@RequestBody ExamNotification notification) {
        try {
            return ResponseEntity.ok(adminWorkflowService.saveNotification(notification));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/payments")
    public ResponseEntity<List<PaymentTransaction>> listPayments(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(paymentService.listTransactions(status));
    }

    @PutMapping("/payments/{id}/verify")
    public ResponseEntity<?> verifyPayment(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {
        try {
            PaymentTransaction updated = paymentService.verifyPaymentByAdmin(
                    id,
                    payload.get("status"),
                    payload.get("verifiedBy"));
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "transaction", updated));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    public record AllocateCenterRequest(
            List<String> candidateIds,
            Long centerId,
            String roomNumber,
            String examDate,
            String examTime,
            String reportingDate,
            String reportingTime,
            String gateClosingTime,
            String examShift) {
    }

    public record GenerateRollsRequest(
            String prefix,
            List<String> candidateIds) {
    }
}
