package com.exam.controller;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.exam.entity.Candidate;
import com.exam.pdf.AdmitCardGenerator;
import com.exam.repository.CandidateRepository;
import com.exam.service.CandidateService;
import com.exam.util.StoragePathUtil;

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

    /**
     * Generates and streams the Admit Card PDF directly as a downloadable attachment.
     */
    @GetMapping("/download/{roll}")
    public ResponseEntity<InputStreamResource> downloadAdmitCardPdf(@PathVariable String roll) {
        String cleanRoll = roll.trim();
        Candidate candidate = findCandidate(cleanRoll);

        if (candidate == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            AdmitCardGenerator generator = new AdmitCardGenerator();
            String pdfPath = generator.generateAdmitCard(candidate);
            if (pdfPath != null) {
                File pdfFile = new File(pdfPath);
                if (pdfFile.exists()) {
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + cleanRoll + "_AdmitCard.pdf\"")
                            .contentType(MediaType.APPLICATION_PDF)
                            .contentLength(pdfFile.length())
                            .body(new InputStreamResource(new FileInputStream(pdfFile)));
                }
            }
        } catch (Exception e) {
            System.err.println("Error downloading admit card PDF: " + e.getMessage());
        }
        return ResponseEntity.internalServerError().build();
    }

    /**
     * Generates and downloads multiple Admit Cards merged into a single printable PDF.
     */
    @GetMapping("/download-bulk")
    public ResponseEntity<InputStreamResource> downloadBulkAdmitCards(
            @RequestParam("rollNumbers") String rollNumbers) {
        if (rollNumbers == null || rollNumbers.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        List<Candidate> targets = new ArrayList<>();
        for (String token : rollNumbers.split("[,;\\r\\n]+")) {
            String clean = token.trim();
            if (clean.isEmpty()) continue;
            Candidate found = findCandidate(clean);
            if (found != null) {
                targets.add(found);
            }
        }

        if (targets.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            AdmitCardGenerator generator = new AdmitCardGenerator();
            String mergedPath = generator.generateBulkAdmitCards(targets);
            if (mergedPath != null) {
                File pdfFile = new File(mergedPath);
                if (pdfFile.exists()) {
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Bulk_AdmitCards.pdf\"")
                            .contentType(MediaType.APPLICATION_PDF)
                            .contentLength(pdfFile.length())
                            .body(new InputStreamResource(new FileInputStream(pdfFile)));
                }
            }
        } catch (Exception e) {
            System.err.println("Error generating bulk admit cards PDF: " + e.getMessage());
        }
        return ResponseEntity.internalServerError().build();
    }

    @GetMapping("/photo/{roll}")
    public ResponseEntity<InputStreamResource> getPhoto(@PathVariable String roll) {
        Candidate c = findCandidate(roll.trim());
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        return serveMedia(
                c.getPhotoData(),
                c.getPhotoContentType(),
                c.getPhotoPath(),
                MediaType.IMAGE_JPEG,
                StoragePathUtil.getPhotoDir());
    }

    @GetMapping("/signature/{roll}")
    public ResponseEntity<InputStreamResource> getSignature(@PathVariable String roll) {
        Candidate c = findCandidate(roll.trim());
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        return serveMedia(
                c.getSignatureData(),
                c.getSignatureContentType(),
                c.getSignaturePath(),
                MediaType.IMAGE_PNG,
                StoragePathUtil.getSignatureDir());
    }

    /**
     * Serves uploaded candidate certificate bytes from the database or disk fallback.
     */
    @GetMapping("/certificate/{roll}")
    public ResponseEntity<InputStreamResource> getCertificate(@PathVariable String roll) {
        Candidate c = findCandidate(roll.trim());
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        return serveMedia(
                c.getCertificateData(),
                c.getCertificateContentType(),
                c.getCertificatePath(),
                MediaType.APPLICATION_PDF,
                StoragePathUtil.getCertificateDir());
    }

    @GetMapping("/aadhaar/{roll}")
    public ResponseEntity<InputStreamResource> getAadhaarCard(@PathVariable String roll) {
        Candidate c = findCandidate(roll.trim());
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        return serveMedia(
                c.getAadhaarCardData(),
                c.getAadhaarCardContentType(),
                c.getAadhaarCardPath(),
                MediaType.APPLICATION_PDF,
                StoragePathUtil.getAadhaarCardDir());
    }

    @GetMapping("/thumb/{roll}")
    public ResponseEntity<InputStreamResource> getThumbPhoto(@PathVariable String roll) {
        Candidate c = findCandidate(roll.trim());
        if (c == null) {
            return ResponseEntity.notFound().build();
        }
        return serveMedia(
                c.getThumbPhotoData(),
                c.getThumbPhotoContentType(),
                c.getThumbPhotoPath(),
                MediaType.IMAGE_JPEG,
                StoragePathUtil.getThumbPhotoDir());
    }

    private ResponseEntity<InputStreamResource> serveMedia(
            byte[] dbBytes,
            String dbContentType,
            String filePath,
            MediaType defaultType,
            String fallbackDir) {
        try {
            if (dbBytes != null && dbBytes.length > 0) {
                MediaType mediaType = (dbContentType != null && !dbContentType.isBlank())
                        ? MediaType.parseMediaType(dbContentType)
                        : defaultType;
                return ResponseEntity.ok()
                        .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                        .contentType(mediaType)
                        .contentLength(dbBytes.length)
                        .body(new InputStreamResource(new ByteArrayInputStream(dbBytes)));
            }

            File file = StoragePathUtil.resolveFile(filePath, fallbackDir);
            if (file != null && file.exists()) {
                String probed = Files.probeContentType(file.toPath());
                MediaType mediaType = (probed != null) ? MediaType.parseMediaType(probed) : defaultType;
                return ResponseEntity.ok()
                        .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                        .contentType(mediaType)
                        .body(new InputStreamResource(new FileInputStream(file)));
            }
        } catch (Exception e) {
            System.err.println("Media retrieval error: " + e.getMessage());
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
        if (c == null) {
            c = candidateRepository.findByApplicationNumber(clean).orElse(null);
        }
        if (c == null) {
            c = candidateRepository.findById(clean).orElse(null);
        }
        return c;
    }
}