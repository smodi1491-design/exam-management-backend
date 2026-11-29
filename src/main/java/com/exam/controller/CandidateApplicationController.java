package com.exam.controller;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.exam.entity.Candidate;
import com.exam.repository.CandidateRepository;

@RestController
@RequestMapping("/api/candidate-portal")
@CrossOrigin(origins = "*")
public class CandidateApplicationController {

    private final CandidateRepository candidateRepository;

    private static final String PHOTO_UPLOAD_DIR = "D:\\ExamDate\\photo\\";
    private static final String SIGN_UPLOAD_DIR = "D:\\ExamDate\\signature\\";

    public CandidateApplicationController(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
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
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            @RequestParam(value = "signature", required = false) MultipartFile signature
    ) {
        try {
            // Generate Application & temporary ID
            String appNo = "APP" + (System.currentTimeMillis() % 1000000);
            String candidateId = "CAND" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            // Prepare save directories
            new File(PHOTO_UPLOAD_DIR).mkdirs();
            new File(SIGN_UPLOAD_DIR).mkdirs();

            String photoPath = "";
            String signPath = "";

            if (photo != null && !photo.isEmpty()) {
                String photoFilename = appNo + "_photo.jpg";
                File destPhoto = new File(PHOTO_UPLOAD_DIR + photoFilename);
                try (FileOutputStream fos = new FileOutputStream(destPhoto)) {
                    fos.write(photo.getBytes());
                }
                photoPath = destPhoto.getAbsolutePath();
            }

            if (signature != null && !signature.isEmpty()) {
                String signFilename = appNo + "_sig.png";
                File destSign = new File(SIGN_UPLOAD_DIR + signFilename);
                try (FileOutputStream fos = new FileOutputStream(destSign)) {
                    fos.write(signature.getBytes());
                }
                signPath = destSign.getAbsolutePath();
            }

            Candidate candidate = new Candidate();
            candidate.setCandidateId(candidateId);
            candidate.setApplicationNumber(appNo);
            candidate.setName(name);
            candidate.setFatherName(fatherName);
            candidate.setMotherName(motherName);
            candidate.setGender(gender);
            candidate.setDateOfBirth(dob);
            candidate.setCategory(category);
            candidate.setPostName(postName);
            candidate.setEmail(email);
            candidate.setMobile(mobile);
            candidate.setCandidateAddress(address);
            candidate.setDistrict(district);
            candidate.setState(state);
            candidate.setPhotoPath(photoPath);
            candidate.setSignaturePath(signPath);

            // Default status pending admin roll number allocation
            candidate.setRollNumber("PENDING");
            candidate.setHallTicketNo("PENDING");

            candidateRepository.save(candidate);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "applicationNumber", appNo,
                    "message", "Application submitted successfully! Awaiting Admin verification and Roll Number allocation."
            ));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", "Application submission failed: " + e.getMessage()));
        }
    }
}