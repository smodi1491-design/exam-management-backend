package com.exam.serviceimpl;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.exam.entity.Candidate;
import com.exam.exception.ResourceNotFoundException;
import com.exam.repository.CandidateRepository;
import com.exam.service.CandidateService;
import com.exam.specification.CandidateSpecification;

@Service
public class CandidateServiceImpl implements CandidateService {

    private final CandidateRepository candidateRepository;

    public CandidateServiceImpl(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @Override
    public Candidate saveCandidate(Candidate candidate) {
        return candidateRepository.save(candidate);
    }

    @Override
    public List<Candidate> getAllCandidates() {
        return candidateRepository.findAll();
    }

    @Override
    public Candidate getCandidateById(String id) {
        return candidateRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with ID : " + id));
    }

    @Override
    public Candidate updateCandidate(String id, Candidate candidate) {

        Candidate existingCandidate = candidateRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with ID : " + id));

        // Core / Existing fields
        existingCandidate.setHallTicketNo(candidate.getHallTicketNo());
        existingCandidate.setName(candidate.getName());
        existingCandidate.setEmail(candidate.getEmail());
        existingCandidate.setMobile(candidate.getMobile());
        existingCandidate.setCourse(candidate.getCourse());
        existingCandidate.setExamName(candidate.getExamName());
        existingCandidate.setExamDate(candidate.getExamDate());
        existingCandidate.setExamCenter(candidate.getExamCenter());
        existingCandidate.setGender(candidate.getGender());
        existingCandidate.setPhotoPath(candidate.getPhotoPath());
        existingCandidate.setSignaturePath(candidate.getSignaturePath());

        // All additional fields
        existingCandidate.setRegistrationNo(candidate.getRegistrationNo());
        existingCandidate.setDateOfBirth(candidate.getDateOfBirth());
        existingCandidate.setCategory(candidate.getCategory());
        existingCandidate.setReportingTime(candidate.getReportingTime());
        existingCandidate.setExamTime(candidate.getExamTime());
        existingCandidate.setCandidateAddress(candidate.getCandidateAddress());
        existingCandidate.setExamShift(candidate.getExamShift());
        existingCandidate.setFatherName(candidate.getFatherName());
        existingCandidate.setMotherName(candidate.getMotherName());
        existingCandidate.setAadhaarNumber(candidate.getAadhaarNumber());
        existingCandidate.setApplicationNumber(candidate.getApplicationNumber());
        existingCandidate.setRollNumber(candidate.getRollNumber());
        existingCandidate.setPostName(candidate.getPostName());
        existingCandidate.setReportingDate(candidate.getReportingDate());
        existingCandidate.setGateClosingTime(candidate.getGateClosingTime());
        existingCandidate.setCenterCode(candidate.getCenterCode());
        existingCandidate.setDistrict(candidate.getDistrict());
        existingCandidate.setState(candidate.getState());
        existingCandidate.setApplicationStatus(candidate.getApplicationStatus());
        existingCandidate.setPaymentStatus(candidate.getPaymentStatus());
        existingCandidate.setRoomNumber(candidate.getRoomNumber());
        existingCandidate.setCertificatePath(candidate.getCertificatePath());
        existingCandidate.setRemarks(candidate.getRemarks());

        return candidateRepository.save(existingCandidate);
    }

    @Override
    public void deleteCandidate(String id) {

        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with ID : " + id));

        candidateRepository.delete(candidate);
    }

    @Override
    public Candidate getCandidateByHallTicket(String query) {

        return candidateRepository.findByHallTicketOrRollNumber(query)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with Roll / Hall Ticket : " + query));
    }

    @Override
    public Candidate getCandidateByEmail(String email) {

        return candidateRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with Email : " + email));
    }

    @Override
    public List<Candidate> getCandidatesByCourse(String course) {

        List<Candidate> list = candidateRepository.findByCourse(course);

        if (list.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No candidates found for course : " + course);
        }

        return list;
    }

    @Override
    public Candidate getCandidateByMobile(String mobile) {

        return candidateRepository.findByMobile(mobile)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with Mobile : " + mobile));
    }

    @Override
    public Candidate getCandidateByApplicationNumber(String applicationNumber) {

        return candidateRepository.findByApplicationNumber(applicationNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with Application Number : " + applicationNumber));
    }

    @Override
    public Candidate getCandidateByRollNumber(String rollNumber) {

        return candidateRepository.findByRollNumber(rollNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found with Roll Number : " + rollNumber));
    }

    @Override
    public Page<Candidate> getCandidatesWithPagination(int page, int size, String sortBy) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));

        return candidateRepository.findAll(pageable);
    }

    @Override
    public Page<Candidate> getCandidatesByCourse(String course,
                                                 int page,
                                                 int size,
                                                 String sortBy) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));

        return candidateRepository.findByCourse(course, pageable);
    }

    @Override
    public Page<Candidate> searchCandidates(
            String course,
            String examCenter,
            String examName,
            int page,
            int size,
            String sortBy) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));

        Specification<Candidate> specification = Specification
                .where(CandidateSpecification.hasCourse(course))
                .and(CandidateSpecification.hasExamCenter(examCenter))
                .and(CandidateSpecification.hasExamName(examName));

        return candidateRepository.findAll(specification, pageable);
    }
}