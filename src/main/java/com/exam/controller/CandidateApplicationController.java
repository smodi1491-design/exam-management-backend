package com.exam.controller;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.exam.entity.Candidate;
import com.exam.entity.ExamNotification;
import com.exam.repository.CandidateRepository;
import com.exam.repository.ExamNotificationRepository;
import com.exam.util.StoragePathUtil;

@RestController
@RequestMapping("/api/candidate-portal")
@CrossOrigin(origins = "*")
public class CandidateApplicationController {

    private final CandidateRepository candidateRepository;
    private final ExamNotificationRepository notificationRepository;

    public CandidateApplicationController(
            CandidateRepository candidateRepository,
            ExamNotificationRepository notificationRepository) {
        this.candidateRepository = candidateRepository;
        this.notificationRepository = notificationRepository;
    }

    @PostMapping("/apply")
    public ResponseEntity<?> submitApplication(
            @RequestParam("name") String name,
            @RequestParam("fatherName") String fatherName,
            @RequestParam("motherName") String motherName,
            @RequestParam("gender") String gender,
            @RequestParam("dob") String dob,
            @RequestParam("category") String category,
            @RequestParam("postName") String postName,
            @RequestParam("email") String email,
            @RequestParam("mobile") String mobile,
            @RequestParam("address") String address,
            @RequestParam("district") String district,
            @RequestParam("state") String state,
            @RequestParam(value = "aadhaarNumber", required = false) String aadhaarNumber,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            @RequestParam(value = "signature", required = false) MultipartFile signature,
            @RequestParam(value = "certificate", required = false) MultipartFile certificate,
            @RequestParam(value = "aadhaarCard", required = false) MultipartFile aadhaarCard,
            @RequestParam(value = "thumbPhoto", required = false) MultipartFile thumbPhoto
    ) {
        try {
            // Generate Application & temporary ID
            String appNo = "APP" + (System.currentTimeMillis() % 1000000);
            String candidateId = "CAND" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            Candidate candidate = new Candidate();
            candidate.setCandidateId(candidateId);
            candidate.setApplicationNumber(appNo);
            candidate.setName(name.trim());
            candidate.setFatherName(fatherName.trim());
            candidate.setMotherName(motherName.trim());
            candidate.setGender(gender);
            candidate.setDateOfBirth(dob);
            candidate.setCategory(category);
            candidate.setPostName(postName);
            candidate.setEmail(email.trim().toLowerCase());
            candidate.setMobile(mobile.replaceAll("\\D", ""));
            candidate.setCandidateAddress(address.trim());
            candidate.setDistrict(district.trim());
            candidate.setState(state.trim());
            if (aadhaarNumber != null && !aadhaarNumber.isBlank()) {
                candidate.setAadhaarNumber(aadhaarNumber.trim());
            }

            storeAttachment(photo, "image/jpeg", StoragePathUtil.getPhotoDir(), appNo + "_photo.jpg",
                    candidate::setPhotoData, candidate::setPhotoContentType, candidate::setPhotoPath);
            storeAttachment(signature, "image/png", StoragePathUtil.getSignatureDir(), appNo + "_sig.png",
                    candidate::setSignatureData, candidate::setSignatureContentType, candidate::setSignaturePath);
            storeAttachment(certificate, "application/pdf", StoragePathUtil.getCertificateDir(), appNo + "_cert.pdf",
                    candidate::setCertificateData, candidate::setCertificateContentType, candidate::setCertificatePath);
            storeAttachment(aadhaarCard, "application/pdf", StoragePathUtil.getAadhaarCardDir(), appNo + "_aadhaar.pdf",
                    candidate::setAadhaarCardData, candidate::setAadhaarCardContentType, candidate::setAadhaarCardPath);
            storeAttachment(thumbPhoto, "image/jpeg", StoragePathUtil.getThumbPhotoDir(), appNo + "_thumb.jpg",
                    candidate::setThumbPhotoData, candidate::setThumbPhotoContentType, candidate::setThumbPhotoPath);

            // Default status pending admin verification and roll number allocation
            candidate.setCourse(postName != null && !postName.isBlank() ? postName : "General Duty");
            candidate.setExamName("BSF Recruitment Examination 2026");
            candidate.setExamDate("TBA");
            candidate.setExamCenter("Pending Allocation");
            candidate.setRollNumber("PENDING");
            candidate.setHallTicketNo("PENDING");
            candidate.setApplicationStatus("PENDING");
            candidate.setPaymentStatus("UNPAID");

            candidateRepository.save(candidate);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "applicationNumber", appNo,
                    "candidateId", candidateId,
                    "message", "Application submitted successfully! Awaiting Admin verification and Roll Number allocation."
            ));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", "Application submission failed: " + e.getMessage()));
        }
    }

    /**
     * Lists active recruitment notifications for the Candidate Home page.
     */
    @GetMapping("/notifications")
    public ResponseEntity<List<ExamNotification>> getActiveNotifications() {
        return ResponseEntity.ok(notificationRepository.findByActiveTrueOrderByCreatedAtDesc());
    }

    /**
     * Looks up application status by Application Number, Roll Number, Hall Ticket, or Email.
     */
    @GetMapping("/status/{identifier}")
    public ResponseEntity<?> getApplicationStatus(@PathVariable String identifier) {
        String clean = identifier.trim();
        Optional<Candidate> opt = candidateRepository.findByApplicationNumber(clean);
        if (opt.isEmpty()) opt = candidateRepository.findByHallTicketOrRollNumber(clean);
        if (opt.isEmpty()) opt = candidateRepository.findByEmail(clean.toLowerCase());
        if (opt.isEmpty()) opt = candidateRepository.findById(clean);

        if (opt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(opt.get());
    }

    private void storeAttachment(
            MultipartFile file,
            String defaultContentType,
            String diskDir,
            String filename,
            java.util.function.Consumer<byte[]> setData,
            java.util.function.Consumer<String> setContentType,
            java.util.function.Consumer<String> setPath) throws java.io.IOException {
        if (file == null || file.isEmpty()) {
            return;
        }
        byte[] bytes = file.getBytes();
        setData.accept(bytes);
        setContentType.accept(file.getContentType() != null ? file.getContentType() : defaultContentType);
        setPath.accept(saveToDisk(diskDir, filename, bytes));
    }

    private String saveToDisk(String dir, String filename, byte[] bytes) {
        try {
            File dest = new File(dir, filename);
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                fos.write(bytes);
            }
            return dest.getAbsolutePath();
        } catch (Exception ignored) {
            return "";
        }
    }
}