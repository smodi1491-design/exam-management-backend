package com.exam.controller;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.exam.entity.Candidate;
import com.exam.pdf.AdmitCardGenerator;
import com.exam.repository.CandidateRepository;
import com.exam.service.CandidateService;

@RestController
@RequestMapping("/api/admitcard")
@CrossOrigin(origins = "*")
public class AdmitCardController {

    private final CandidateService candidateService;
    private final CandidateRepository candidateRepository;

    public AdmitCardController(CandidateService candidateService, CandidateRepository candidateRepository) {
        this.candidateService = candidateService;
        this.candidateRepository = candidateRepository;
    }

    @GetMapping("/get/{roll}")
    public ResponseEntity<Candidate> getAndSaveAdmitCard(@PathVariable String roll) {
        String cleanRoll = roll.trim();
        Candidate candidate = findCandidate(cleanRoll);

        if (candidate == null) {
            return ResponseEntity.notFound().build();
        }

        // Save PDF to D:\ExamDate\pdf\Admit_Cards\
        try {
            AdmitCardGenerator generator = new AdmitCardGenerator();
            generator.generateAdmitCard(candidate);
        } catch (Exception e) {
            System.err.println("Error saving admit card PDF: " + e.getMessage());
        }

        return ResponseEntity.ok(candidate);
    }

    @GetMapping("/photo/{roll}")
    public ResponseEntity<InputStreamResource> getPhoto(@PathVariable String roll) {
        try {
            Candidate c = findCandidate(roll.trim());
            if (c != null && c.getPhotoPath() != null && !c.getPhotoPath().trim().isEmpty()) {
                File file = new File(c.getPhotoPath().trim().replace("/", File.separator).replace("\\", File.separator));
                if (file.exists()) {
                    String contentType = Files.probeContentType(file.toPath());
                    MediaType mediaType = (contentType != null) ? MediaType.parseMediaType(contentType) : MediaType.IMAGE_JPEG;
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                            .contentType(mediaType)
                            .body(new InputStreamResource(new FileInputStream(file)));
                } else {
                    System.err.println("Photo file not found on disk at: " + file.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            System.err.println("Photo retrieval error: " + e.getMessage());
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/signature/{roll}")
    public ResponseEntity<InputStreamResource> getSignature(@PathVariable String roll) {
        try {
            Candidate c = findCandidate(roll.trim());
            if (c != null && c.getSignaturePath() != null && !c.getSignaturePath().trim().isEmpty()) {
                File file = new File(c.getSignaturePath().trim().replace("/", File.separator).replace("\\", File.separator));
                if (file.exists()) {
                    String contentType = Files.probeContentType(file.toPath());
                    MediaType mediaType = (contentType != null) ? MediaType.parseMediaType(contentType) : MediaType.IMAGE_PNG;
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                            .contentType(mediaType)
                            .body(new InputStreamResource(new FileInputStream(file)));
                } else {
                    System.err.println("Signature file not found on disk at: " + file.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            System.err.println("Signature retrieval error: " + e.getMessage());
        }
        return ResponseEntity.notFound().build();
    }

    private Candidate findCandidate(String identifier) {
        String clean = identifier.trim();
        Candidate c = null;
        try {
            c = candidateService.getCandidateByRollNumber(clean);
        } catch (Exception ignored) {}
        if (c == null) {
            try {
                c = candidateService.getCandidateByHallTicket(clean);
            } catch (Exception ignored) {}
        }
        if (c == null) {
            c = candidateRepository.findByHallTicketOrRollNumber(clean).orElse(null);
        }
        return c;
    }
}