package com.exam.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.exam.entity.PaymentTransaction;
import com.exam.service.PaymentService;

/**
 * Candidate-facing fee payment endpoints (create order, confirm payment, view receipt).
 */
@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-order")
    public ResponseEntity<?> createOrder(@RequestBody CreateOrderRequest request) {
        try {
            PaymentTransaction tx = paymentService.createOrder(
                    request.applicationNumber(),
                    request.amount(),
                    request.paymentMethod());
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "transaction", tx));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/confirm")
    public ResponseEntity<?> confirmPayment(@RequestBody ConfirmPaymentRequest request) {
        if (request == null || request.transactionRef() == null || request.transactionRef().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "transactionRef is required"));
        }
        PaymentTransaction tx = paymentService.confirmPayment(
                request.transactionRef(),
                request.paymentId(),
                request.paymentMethod());
        return ResponseEntity.ok(Map.of(
                "success", true,
                "transaction", tx,
                "message", "Application fee paid successfully!"));
    }

    @GetMapping("/receipt/{applicationNumber}")
    public ResponseEntity<?> getReceipt(@PathVariable String applicationNumber) {
        Optional<PaymentTransaction> tx = paymentService.getLatestReceipt(applicationNumber);
        if (tx.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(tx.get());
    }

    public record CreateOrderRequest(String applicationNumber, Double amount, String paymentMethod) {
    }

    public record ConfirmPaymentRequest(String transactionRef, String paymentId, String paymentMethod) {
    }
}
