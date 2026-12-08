package com.exam.service;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.stereotype.Service;

import com.exam.entity.Candidate;
import com.exam.pdf.AdmitCardGenerator;
import com.exam.repository.CandidateRepository;
import com.exam.util.StoragePathUtil;

@Service
public class BundleService {

    private final CandidateService candidateService;
    private final CandidateRepository candidateRepository;

    public BundleService(CandidateService candidateService, CandidateRepository candidateRepository) {
        this.candidateService = candidateService;
        this.candidateRepository = candidateRepository;
    }

    public byte[] createCandidateZipBundle(String identifier) throws Exception {
        String clean = identifier.trim();
        Candidate c = findCandidate(clean);

        if (c == null) {
            throw new RuntimeException("Candidate not found for roll: " + clean);
        }

        String roll = (c.getRollNumber() != null && !c.getRollNumber().trim().isEmpty())
                ? c.getRollNumber().trim()
                : (c.getHallTicketNo() != null ? c.getHallTicketNo().trim() : c.getCandidateId());

        // 1. Ensure Admit Card PDF exists
        AdmitCardGenerator admitCardGen = new AdmitCardGenerator();
        String admitCardPath = admitCardGen.generateAdmitCard(c);

        // 2. Locate generated PDFs from portable storage directories
        File admitCardFile = new File(admitCardPath);
        File stickerFile = new File(StoragePathUtil.getStickerPdfDir(), roll + "_Sticker.pdf");
        File attendanceFile = new File(StoragePathUtil.getAttendancePdfDir(), roll + "_Attendance.pdf");

        // 3. Compress into ZIP archive in-memory
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            
            // Add Admit Card
            if (admitCardFile.exists()) {
                addFileToZip(zos, admitCardFile, roll + "_AdmitCard.pdf");
            }

            // Add Sticker (if present)
            if (stickerFile.exists()) {
                addFileToZip(zos, stickerFile, roll + "_BenchSticker.pdf");
            }

            // Add Attendance Sheet (if present)
            if (attendanceFile.exists()) {
                addFileToZip(zos, attendanceFile, roll + "_AttendanceSheet.pdf");
            }
        }

        return baos.toByteArray();
    }

    private void addFileToZip(ZipOutputStream zos, File file, String entryName) throws Exception {
        try (FileInputStream fis = new FileInputStream(file)) {
            ZipEntry zipEntry = new ZipEntry(entryName);
            zos.putNextEntry(zipEntry);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = fis.read(buffer)) >= 0) {
                zos.write(buffer, 0, length);
            }
            zos.closeEntry();
        }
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