package com.exam.controller;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.exam.entity.Candidate;
import com.exam.pdf.AttendanceSheetGenerator;
import com.exam.repository.CandidateRepository;
import com.exam.service.CandidateService;
import com.exam.util.HallTicketGenerator;

@RestController
@RequestMapping("/api/attendance")
@CrossOrigin(origins = "*")
public class AttendanceController {

    private final CandidateService candidateService;
    private final CandidateRepository candidateRepository;
    private static final int PER_PAGE = 6;

    public AttendanceController(CandidateService candidateService, CandidateRepository candidateRepository) {
        this.candidateService = candidateService;
        this.candidateRepository = candidateRepository;
    }

    // Natural numeric sorting (e.g., RL700001 -> 700001)
    private static final Comparator<Candidate> NUMERIC_ROLL_COMPARATOR = (c1, c2) -> {
        String r1 = c1.getRollNumber() != null ? c1.getRollNumber() : (c1.getHallTicketNo() != null ? c1.getHallTicketNo() : "0");
        String r2 = c2.getRollNumber() != null ? c2.getRollNumber() : (c2.getHallTicketNo() != null ? c2.getHallTicketNo() : "0");
        
        long n1 = extractNumber(r1);
        long n2 = extractNumber(r2);
        if (n1 != n2) {
            return Long.compare(n1, n2);
        }
        return r1.compareToIgnoreCase(r2);
    };

    private static long extractNumber(String str) {
        String digits = str.replaceAll("\\D+", "");
        if (digits.isEmpty()) return 0;
        try {
            return Long.parseLong(digits);
        } catch (Exception e) {
            return 0;
        }
    }

    @GetMapping("/download")
    public ResponseEntity<InputStreamResource> downloadAttendance(
            @RequestParam(required = false) String rollNumbers) throws Exception {

        List<Candidate> finalCandidatesList = new ArrayList<>();
        Set<String> processedPages = new HashSet<>();

        if (rollNumbers != null && !rollNumbers.trim().isEmpty()) {
            String[] rolls = rollNumbers.split("[,;\\r\\n]+");

            for (String r : rolls) {
                String target = r.trim();
                if (target.isEmpty()) continue;

                Candidate searched = null;
                try {
                    searched = candidateService.getCandidateByRollNumber(target);
                } catch (Exception e1) {
                    try {
                        searched = candidateService.getCandidateByHallTicket(target);
                    } catch (Exception ignored) {}
                }

                if (searched != null && searched.getExamCenter() != null) {
                    List<Candidate> centerList = new ArrayList<>(candidateRepository.findByExamCenter(searched.getExamCenter()));

                    // 1. Sort strictly in ascending numerical order
                    centerList.sort(NUMERIC_ROLL_COMPARATOR);

                    int foundIndex = -1;
                    for (int i = 0; i < centerList.size(); i++) {
                        Candidate c = centerList.get(i);
                        if (target.equalsIgnoreCase(c.getRollNumber()) || target.equalsIgnoreCase(c.getHallTicketNo())) {
                            foundIndex = i;
                            break;
                        }
                    }

                    if (foundIndex != -1) {
                        int pageStart = (foundIndex / PER_PAGE) * PER_PAGE;
                        String pageKey = searched.getExamCenter() + "_PAGE_" + pageStart;

                        if (!processedPages.contains(pageKey)) {
                            processedPages.add(pageKey);
                            int pageEnd = Math.min(pageStart + PER_PAGE, centerList.size());
                            finalCandidatesList.addAll(centerList.subList(pageStart, pageEnd));
                        }
                    }
                }
            }
        }

        if (finalCandidatesList.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        // Final sort so Page 1 comes first, Page 2 second, etc.
        finalCandidatesList.sort(NUMERIC_ROLL_COMPARATOR);

        AttendanceSheetGenerator generator = new AttendanceSheetGenerator();
        Candidate first = finalCandidatesList.get(0);
        String room = HallTicketGenerator.resolveRoomNumber(first.getRoomNumber(), first.getRollNumber());
        String path = generator.generateAttendanceSheet(finalCandidatesList, first.getExamCenter(), room);

        File file = new File(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=AttendanceSheet.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(new InputStreamResource(new FileInputStream(file)));
    }
}