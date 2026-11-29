package com.exam.image;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.exam.entity.Candidate;
import com.exam.repository.CandidateRepository;

@RestController
@RequestMapping("/api/images")
@CrossOrigin(origins = "http://localhost:3000")
public class ImageController {

    private final CandidateRepository candidateRepository;

    public ImageController(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @GetMapping("/photo/{hallTicketNo}")
    public ResponseEntity<byte[]> getPhoto(
            @PathVariable String hallTicketNo) throws IOException {

        Candidate candidate = candidateRepository
                .findByHallTicketNo(hallTicketNo)
                .orElse(null);

        if (candidate == null || candidate.getPhotoPath() == null) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(candidate.getPhotoPath());

        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        byte[] image = Files.readAllBytes(file.toPath());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE)
                .body(image);
    }

    @GetMapping("/signature/{hallTicketNo}")
    public ResponseEntity<byte[]> getSignature(
            @PathVariable String hallTicketNo) throws IOException {

        Candidate candidate = candidateRepository
                .findByHallTicketNo(hallTicketNo)
                .orElse(null);

        if (candidate == null || candidate.getSignaturePath() == null) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(candidate.getSignaturePath());

        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        byte[] image = Files.readAllBytes(file.toPath());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_JPEG_VALUE)
                .body(image);
    }
}