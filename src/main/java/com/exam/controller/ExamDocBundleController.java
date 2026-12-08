package com.exam.controller;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.exam.entity.Candidate;
import com.exam.pdf.AdmitCardGenerator;
import com.exam.pdf.AttendanceSheetGenerator;
import com.exam.pdf.StickerSheetGenerator;
import com.exam.repository.CandidateRepository;
import com.exam.util.HallTicketGenerator;

@RestController
@RequestMapping("/api/bundle")
@CrossOrigin(origins = "*")
public class ExamDocBundleController {

    private final CandidateRepository candidateRepository;

    public ExamDocBundleController(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @GetMapping("/download-zip")
    public ResponseEntity<byte[]> downloadExamBundleZip(@RequestParam(required = false) String rollNumbers) {
        try {
            List<Candidate> candidates = new ArrayList<>();
            if (rollNumbers != null && !rollNumbers.trim().isEmpty()) {
                for (String r : rollNumbers.split("[,;\\r\\n]+")) {
                    String clean = r.trim();
                    if (!clean.isEmpty()) {
                        candidateRepository.findByHallTicketOrRollNumber(clean).ifPresent(candidates::add);
                    }
                }
            }

            if (candidates.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(baos);

            Candidate first = candidates.get(0);
            String room = HallTicketGenerator.resolveRoomNumber(first.getRoomNumber(), first.getRollNumber());

            // 1. Attendance Sheet
            AttendanceSheetGenerator attGen = new AttendanceSheetGenerator();
            String attPath = attGen.generateAttendanceSheet(candidates, first.getExamCenter(), room);
            addFileToZip(zos, "Attendance_Sheet.pdf", attPath);

            // 2. Bench Stickers
            StickerSheetGenerator stickGen = new StickerSheetGenerator();
            String stickPath = stickGen.generateStickerSheet(candidates, first.getExamCenter(), room);
            addFileToZip(zos, "Bench_Stickers.pdf", stickPath);

            // 3. Admit Cards -> \Admit_Cards\
            AdmitCardGenerator admitGen = new AdmitCardGenerator();
            for (Candidate c : candidates) {
                String admitPath = admitGen.generateAdmitCard(c);
                String roll = c.getRollNumber() != null ? c.getRollNumber() : c.getHallTicketNo();
                addFileToZip(zos, "Admit_Cards/" + roll + "_AdmitCard.pdf", admitPath);
            }

            zos.close();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Exam_Documents_Bundle.zip")
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    private void addFileToZip(ZipOutputStream zos, String entryName, String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) return;

        ZipEntry zipEntry = new ZipEntry(entryName);
        zos.putNextEntry(zipEntry);

        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[4096];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, length);
            }
        }
        zos.closeEntry();
    }
}