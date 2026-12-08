package com.exam.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.exam.entity.Candidate;
import com.exam.entity.ExamCenter;
import com.exam.entity.ExamNotification;
import com.exam.exception.ResourceNotFoundException;
import com.exam.repository.CandidateRepository;
import com.exam.repository.ExamCenterRepository;
import com.exam.repository.ExamNotificationRepository;
import com.exam.util.HallTicketGenerator;

/**
 * Coordinates Admin workflows: verification, center/room allocation,
 * sequential roll number generation, district reports, and notifications.
 */
@Service
public class AdminWorkflowService {

    private static final Set<String> VALID_STATUSES = Set.of("PENDING", "VERIFIED", "APPROVED", "REJECTED");

    private final CandidateRepository candidateRepository;
    private final ExamCenterRepository examCenterRepository;
    private final ExamNotificationRepository notificationRepository;

    public AdminWorkflowService(
            CandidateRepository candidateRepository,
            ExamCenterRepository examCenterRepository,
            ExamNotificationRepository notificationRepository) {
        this.candidateRepository = candidateRepository;
        this.examCenterRepository = examCenterRepository;
        this.notificationRepository = notificationRepository;
    }

    /**
     * Ensures any existing candidate records without a room number get one assigned automatically.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void backfillMissingRoomNumbers() {
        List<Candidate> all = candidateRepository.findAll();
        List<Candidate> missingRoom = new ArrayList<>();
        for (Candidate c : all) {
            if (c.getRoomNumber() == null || c.getRoomNumber().isBlank()) {
                c.setRoomNumber(HallTicketGenerator.randomRoomNumber());
                missingRoom.add(c);
            }
        }
        if (!missingRoom.isEmpty()) {
            candidateRepository.saveAll(missingRoom);
        }
    }

    /**
     * Lists candidates filtered optionally by applicationStatus, district, paymentStatus, and keyword.
     */
    public List<Candidate> listCandidates(String status, String district, String paymentStatus, String search) {
        List<Candidate> all = candidateRepository.findAll();
        String q = (search != null) ? search.trim().toLowerCase() : "";

        return all.stream()
                .filter(c -> status == null || status.isBlank()
                        || status.equalsIgnoreCase(safeValue(c.getApplicationStatus(), "PENDING")))
                .filter(c -> district == null || district.isBlank()
                        || district.equalsIgnoreCase(safeValue(c.getDistrict(), "")))
                .filter(c -> paymentStatus == null || paymentStatus.isBlank()
                        || paymentStatus.equalsIgnoreCase(safeValue(c.getPaymentStatus(), "UNPAID")))
                .filter(c -> q.isEmpty() || matchesSearch(c, q))
                .collect(Collectors.toList());
    }

    /**
     * Approves, verifies, or rejects a candidate application.
     */
    @Transactional
    public Candidate verifyCandidate(String candidateId, String status, String remarks) {
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid status. Allowed: " + VALID_STATUSES);
        }

        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with ID: " + candidateId));

        candidate.setApplicationStatus(normalizedStatus);
        if (remarks != null) {
            candidate.setRemarks(remarks.trim());
        }
        return candidateRepository.save(candidate);
    }

    public List<ExamCenter> listCenters() {
        return examCenterRepository.findAll();
    }

    public ExamCenter saveCenter(ExamCenter center) {
        if (center.getCenterCode() == null || center.getCenterCode().isBlank()) {
            throw new IllegalArgumentException("Center code is required");
        }
        center.setCenterCode(center.getCenterCode().trim().toUpperCase());
        return examCenterRepository.save(center);
    }

    /**
     * Allocates an exam center, room numbers, and schedule fields to selected candidates.
     */
    @Transactional
    public List<Candidate> allocateCenter(
            List<String> candidateIds,
            Long centerId,
            String roomNumber,
            String examDate,
            String examTime,
            String reportingDate,
            String reportingTime,
            String gateClosingTime,
            String examShift) {

        ExamCenter center = examCenterRepository.findById(centerId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam Center not found with ID: " + centerId));

        List<Candidate> targets = resolveTargetCandidates(candidateIds);
        int existingCount = candidateRepository.findByExamCenter(center.getCenterName()).size();
        int capacity = Math.max(center.getCapacityPerRoom(), 1);

        List<Candidate> updated = new ArrayList<>();
        for (int i = 0; i < targets.size(); i++) {
            Candidate c = targets.get(i);
            c.setExamCenter(center.getCenterName());
            c.setCenterCode(center.getCenterCode());
            if (c.getDistrict() == null || c.getDistrict().isBlank()) {
                c.setDistrict(center.getDistrict());
            }
            if (c.getState() == null || c.getState().isBlank()) {
                c.setState(center.getState());
            }

            if (roomNumber != null && !roomNumber.isBlank()) {
                c.setRoomNumber(roomNumber.trim());
            } else {
                int roomOffset = (existingCount + i) / capacity;
                c.setRoomNumber("Room-" + (101 + roomOffset));
            }

            if (examDate != null && !examDate.isBlank()) c.setExamDate(examDate.trim());
            if (examTime != null && !examTime.isBlank()) c.setExamTime(examTime.trim());
            if (reportingDate != null && !reportingDate.isBlank()) c.setReportingDate(reportingDate.trim());
            if (reportingTime != null && !reportingTime.isBlank()) c.setReportingTime(reportingTime.trim());
            if (gateClosingTime != null && !gateClosingTime.isBlank()) c.setGateClosingTime(gateClosingTime.trim());
            if (examShift != null && !examShift.isBlank()) c.setExamShift(examShift.trim());

            updated.add(candidateRepository.save(c));
        }
        return updated;
    }

    /**
     * Generates sequential Roll Numbers and Hall Ticket Numbers for candidates missing them.
     */
    @Transactional
    public List<Candidate> generateRollNumbers(String prefix, List<String> candidateIds) {
        String rollPrefix = (prefix == null || prefix.isBlank())
                ? HallTicketGenerator.DEFAULT_ROLL_PREFIX
                : prefix.trim().toUpperCase();

        List<Candidate> allCandidates = candidateRepository.findAll();
        List<String> existingRolls = allCandidates.stream()
                .map(Candidate::getRollNumber)
                .collect(Collectors.toList());
        int nextSeq = HallTicketGenerator.nextSequenceForPrefix(existingRolls, rollPrefix);

        List<Candidate> targets = (candidateIds == null || candidateIds.isEmpty())
                ? allCandidates.stream()
                        .filter(c -> !"REJECTED".equalsIgnoreCase(c.getApplicationStatus()))
                        .collect(Collectors.toList())
                : resolveTargetCandidates(candidateIds);

        List<Candidate> updated = new ArrayList<>();
        for (Candidate c : targets) {
            if (!needsRollNumber(c)) {
                continue;
            }
            c.setRollNumber(HallTicketGenerator.formatRollNumber(rollPrefix, nextSeq));
            if (c.getHallTicketNo() == null || c.getHallTicketNo().isBlank()
                    || "PENDING".equalsIgnoreCase(c.getHallTicketNo())) {
                c.setHallTicketNo(HallTicketGenerator.formatHallTicketNumber(HallTicketGenerator.DEFAULT_HALL_TICKET_PREFIX, nextSeq));
            }
            if (c.getApplicationStatus() == null || "PENDING".equalsIgnoreCase(c.getApplicationStatus())
                    || "VERIFIED".equalsIgnoreCase(c.getApplicationStatus())) {
                c.setApplicationStatus("APPROVED");
            }
            updated.add(candidateRepository.save(c));
            nextSeq++;
        }
        return updated;
    }

    /**
     * Computes summary statistics for the Admin dashboard and reports.
     */
    public Map<String, Object> getSummaryReport() {
        List<Candidate> all = candidateRepository.findAll();
        long pending = countByStatus(all, "PENDING");
        long verified = countByStatus(all, "VERIFIED");
        long approved = countByStatus(all, "APPROVED");
        long rejected = countByStatus(all, "REJECTED");
        long paid = all.stream().filter(c -> "PAID".equalsIgnoreCase(c.getPaymentStatus())).count();
        long rollAssigned = all.stream().filter(c -> !needsRollNumber(c)).count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalCandidates", all.size());
        summary.put("pending", pending);
        summary.put("verified", verified);
        summary.put("approved", approved);
        summary.put("rejected", rejected);
        summary.put("paid", paid);
        summary.put("unpaid", all.size() - paid);
        summary.put("rollAssigned", rollAssigned);
        summary.put("totalCenters", examCenterRepository.count());
        summary.put("totalNotifications", notificationRepository.count());
        return summary;
    }

    /**
     * Aggregates candidate counts and lists grouped by district.
     */
    public List<Map<String, Object>> getDistrictWiseReport() {
        List<Candidate> all = candidateRepository.findAll();
        Map<String, List<Candidate>> grouped = new LinkedHashMap<>();
        for (Candidate c : all) {
            String district = safeValue(c.getDistrict(), "Unassigned");
            grouped.computeIfAbsent(district, k -> new ArrayList<>()).add(c);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<Candidate>> entry : grouped.entrySet()) {
            List<Candidate> list = entry.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("district", entry.getKey());
            row.put("totalCandidates", list.size());
            row.put("pending", countByStatus(list, "PENDING"));
            row.put("verified", countByStatus(list, "VERIFIED"));
            row.put("approved", countByStatus(list, "APPROVED"));
            row.put("rejected", countByStatus(list, "REJECTED"));
            row.put("paid", list.stream().filter(c -> "PAID".equalsIgnoreCase(c.getPaymentStatus())).count());
            row.put("candidates", list);
            rows.add(row);
        }
        return rows;
    }

    public List<ExamNotification> listNotifications(boolean activeOnly) {
        return activeOnly
                ? notificationRepository.findByActiveTrueOrderByCreatedAtDesc()
                : notificationRepository.findAll();
    }

    public ExamNotification saveNotification(ExamNotification notification) {
        if (notification.getTitle() == null || notification.getTitle().isBlank()
                || notification.getAdvertisementNo() == null || notification.getAdvertisementNo().isBlank()) {
            throw new IllegalArgumentException("Notification title and advertisement number are required");
        }
        return notificationRepository.save(notification);
    }

    private List<Candidate> resolveTargetCandidates(List<String> candidateIds) {
        if (candidateIds == null || candidateIds.isEmpty()) {
            throw new IllegalArgumentException("At least one candidate ID must be selected");
        }
        List<Candidate> found = candidateRepository.findAllById(candidateIds);
        if (found.isEmpty()) {
            throw new ResourceNotFoundException("No matching candidates found for the selected IDs");
        }
        return found;
    }

    private boolean needsRollNumber(Candidate c) {
        return c.getRollNumber() == null
                || c.getRollNumber().isBlank()
                || "PENDING".equalsIgnoreCase(c.getRollNumber().trim());
    }

    private long countByStatus(List<Candidate> list, String target) {
        return list.stream()
                .filter(c -> target.equalsIgnoreCase(safeValue(c.getApplicationStatus(), "PENDING")))
                .count();
    }

    private boolean matchesSearch(Candidate c, String q) {
        return safeValue(c.getName(), "").toLowerCase().contains(q)
                || safeValue(c.getApplicationNumber(), "").toLowerCase().contains(q)
                || safeValue(c.getRollNumber(), "").toLowerCase().contains(q)
                || safeValue(c.getEmail(), "").toLowerCase().contains(q)
                || safeValue(c.getMobile(), "").toLowerCase().contains(q)
                || safeValue(c.getDistrict(), "").toLowerCase().contains(q);
    }

    private String safeValue(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}
