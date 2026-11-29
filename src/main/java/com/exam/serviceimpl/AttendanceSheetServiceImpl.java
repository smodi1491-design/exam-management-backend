package com.exam.serviceimpl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.exam.entity.Candidate;
import com.exam.pdf.AttendanceSheetGenerator;
import com.exam.repository.CandidateRepository;
import com.exam.service.AttendanceSheetService;

@Service
public class AttendanceSheetServiceImpl implements AttendanceSheetService {

    @Autowired
    private CandidateRepository candidateRepository;

    @Override
    public String generateAttendanceSheet(String examCenter, String roomNumber) {
        List<Candidate> candidates = candidateRepository.findByExamCenter(examCenter);

        if (candidates == null || candidates.isEmpty()) {
            throw new RuntimeException("No candidates found for center: " + examCenter);
        }

        AttendanceSheetGenerator generator = new AttendanceSheetGenerator();
        generator.generateAttendanceSheet(candidates, examCenter, roomNumber);

        return "D:\\ExamDate\\AttendanceSheet.pdf";
    }
}