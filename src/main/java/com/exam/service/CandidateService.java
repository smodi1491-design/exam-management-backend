package com.exam.service;

import java.util.List;
import org.springframework.data.domain.Page;
import com.exam.entity.Candidate;

public interface CandidateService {

    Candidate saveCandidate(Candidate candidate);

    List<Candidate> getAllCandidates();

    Candidate getCandidateById(String id);

    Candidate updateCandidate(String id, Candidate candidate);

    void deleteCandidate(String id);

    Candidate getCandidateByHallTicket(String hallTicketNo);

    Candidate getCandidateByEmail(String email);

    List<Candidate> getCandidatesByCourse(String course);

    Candidate getCandidateByMobile(String mobile);

    // Pagination + Sorting
    Page<Candidate> getCandidatesWithPagination(int page, int size, String sortBy);

    // Course + Pagination + Sorting
    Page<Candidate> getCandidatesByCourse(String course, int page, int size, String sortBy);

    // Dynamic Search with Pagination
    Page<Candidate> searchCandidates(
            String course,
            String examCenter,
            String examName,
            int page,
            int size,
            String sortBy);

    // Search methods
    Candidate getCandidateByApplicationNumber(String applicationNumber);

    Candidate getCandidateByRollNumber(String rollNumber);
}