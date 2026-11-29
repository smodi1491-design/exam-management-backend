package com.exam.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.exam.service.BundleService;

@RestController
@RequestMapping("/api/bundle")
@CrossOrigin(origins = "*")
public class BundleController {

    private final BundleService bundleService;

    public BundleController(BundleService bundleService) {
        this.bundleService = bundleService;
    }

    @GetMapping("/download-zip/{roll}")
    public ResponseEntity<byte[]> downloadZipBundle(@PathVariable String roll) {
        try {
            byte[] zipData = bundleService.createCandidateZipBundle(roll);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + roll.trim() + "_Complete_Exam_Bundle.zip\"")
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .body(zipData);

        } catch (Exception e) {
            System.err.println("Error generating zip: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }
}