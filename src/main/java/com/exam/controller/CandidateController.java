package com.exam.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.exam.entity.Candidate;
import com.exam.service.CandidateService;

@RestController
@RequestMapping("/api/candidates")
@CrossOrigin(origins = "*")
@Tag(name = "Candidate API", description = "Exam Management System Candidate Operations")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    // Register Candidate
    @Operation(summary = "Register a new Candidate", description = "Registers a new candidate in the Exam Management System")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Candidate Registered Successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid Candidate Data")
    })
    @PostMapping("/register")
    public ResponseEntity<Candidate> registerCandidate(@Valid @RequestBody Candidate candidate) {
        Candidate savedCandidate = candidateService.saveCandidate(candidate);
        return new ResponseEntity<>(savedCandidate, HttpStatus.CREATED);
    }

    // Get All Candidates
    @Operation(summary = "Get All Candidates", description = "Returns the list of all registered candidates")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidates Retrieved Successfully")
    })
    @GetMapping
    public ResponseEntity<List<Candidate>> getAllCandidates() {
        return new ResponseEntity<>(candidateService.getAllCandidates(), HttpStatus.OK);
    }

    // Get Candidate By ID (Changed Long id to String id)
    @Operation(summary = "Get Candidate by ID", description = "Returns candidate details using Candidate ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Found"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Candidate> getCandidateById(
            @Parameter(description = "Candidate ID") @PathVariable String id) {
        Candidate candidate = candidateService.getCandidateById(id);
        return new ResponseEntity<>(candidate, HttpStatus.OK);
    }

    // Update Candidate (Changed Long id to String id)
    @Operation(summary = "Update Candidate", description = "Updates Candidate Details")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Updated Successfully"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found"),
            @ApiResponse(responseCode = "400", description = "Invalid Candidate Data")
    })
    @PutMapping("/{id}")
    public ResponseEntity<Candidate> updateCandidate(
            @Parameter(description = "Candidate ID") @PathVariable String id,
            @Valid @RequestBody Candidate candidate) {
        Candidate updatedCandidate = candidateService.updateCandidate(id, candidate);
        return new ResponseEntity<>(updatedCandidate, HttpStatus.OK);
    }

    // Delete Candidate (Changed Long id to String id)
    @Operation(summary = "Delete Candidate", description = "Deletes Candidate using Candidate ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Deleted Successfully"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCandidate(
            @Parameter(description = "Candidate ID") @PathVariable String id) {
        candidateService.deleteCandidate(id);
        return new ResponseEntity<>("Candidate deleted successfully", HttpStatus.OK);
    }

    // Search Candidate By Hall Ticket
    @Operation(summary = "Get Candidate by Hall Ticket", description = "Search Candidate using Hall Ticket Number")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Found"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @GetMapping("/hallticket/{hallTicketNo}")
    public ResponseEntity<Candidate> getCandidateByHallTicket(
            @Parameter(description = "Hall Ticket Number") @PathVariable String hallTicketNo) {

        Candidate candidate = candidateService.getCandidateByHallTicket(hallTicketNo);

        System.out.println("==========================");
        System.out.println("Hall Ticket      : " + candidate.getHallTicketNo());
        System.out.println("Father Name      : " + candidate.getFatherName());
        System.out.println("Mother Name      : " + candidate.getMotherName());
        System.out.println("Application No   : " + candidate.getApplicationNumber());
        System.out.println("Roll Number      : " + candidate.getRollNumber());
        System.out.println("Post Name        : " + candidate.getPostName());
        System.out.println("District         : " + candidate.getDistrict());
        System.out.println("State            : " + candidate.getState());
        System.out.println("==========================");

        return ResponseEntity.ok(candidate);
    }

    // Search Candidate By Application Number
    @Operation(summary = "Get Candidate by Application Number", description = "Search Candidate using Application Number")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Found"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @GetMapping("/application/{applicationNumber}")
    public ResponseEntity<Candidate> getCandidateByApplicationNumber(
            @Parameter(description = "Application Number") @PathVariable String applicationNumber) {
        Candidate candidate = candidateService.getCandidateByApplicationNumber(applicationNumber);
        return new ResponseEntity<>(candidate, HttpStatus.OK);
    }

    // Search Candidate By Roll Number
    @Operation(summary = "Get Candidate by Roll Number", description = "Search Candidate using Roll Number")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Found"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @GetMapping("/rollnumber/{rollNumber}")
    public ResponseEntity<Candidate> getCandidateByRollNumber(
            @Parameter(description = "Roll Number") @PathVariable String rollNumber) {
        Candidate candidate = candidateService.getCandidateByRollNumber(rollNumber);
        return new ResponseEntity<>(candidate, HttpStatus.OK);
    }

    // Search Candidate By Email
    @Operation(summary = "Get Candidate by Email", description = "Search Candidate using Email Address")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Found"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @GetMapping("/email/{email}")
    public ResponseEntity<Candidate> getCandidateByEmail(
            @Parameter(description = "Candidate Email") @PathVariable String email) {
        Candidate candidate = candidateService.getCandidateByEmail(email);
        return new ResponseEntity<>(candidate, HttpStatus.OK);
    }

    // Search Candidates By Course
    @Operation(summary = "Get Candidates by Course", description = "Returns all candidates enrolled in a particular course")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidates Found")
    })
    @GetMapping("/course/{course}")
    public ResponseEntity<List<Candidate>> getCandidatesByCourse(
            @Parameter(description = "Course Name") @PathVariable String course) {
        List<Candidate> candidates = candidateService.getCandidatesByCourse(course);
        return new ResponseEntity<>(candidates, HttpStatus.OK);
    }

    // Search Candidate By Mobile
    @Operation(summary = "Get Candidate by Mobile Number", description = "Search Candidate using Mobile Number")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Candidate Found"),
            @ApiResponse(responseCode = "404", description = "Candidate Not Found")
    })
    @GetMapping("/mobile/{mobile}")
    public ResponseEntity<Candidate> getCandidateByMobile(
            @Parameter(description = "10-digit Mobile Number") @PathVariable String mobile) {
        Candidate candidate = candidateService.getCandidateByMobile(mobile);
        return new ResponseEntity<>(candidate, HttpStatus.OK);
    }

    // Pagination + Sorting
    @Operation(summary = "Get Candidates with Pagination and Sorting")
    @GetMapping("/page")
    public ResponseEntity<Page<Candidate>> getCandidatesWithPagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "candidateId") String sortBy) {
        return ResponseEntity.ok(
                candidateService.getCandidatesWithPagination(page, size, sortBy));
    }

    // Course + Pagination + Sorting
    @Operation(summary = "Get Candidates By Course with Pagination and Sorting")
    @GetMapping("/course/page")
    public ResponseEntity<Page<Candidate>> getCandidatesByCourseWithPagination(
            @RequestParam String course,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "candidateId") String sortBy) {
        Page<Candidate> candidates =
                candidateService.getCandidatesByCourse(course, page, size, sortBy);
        return ResponseEntity.ok(candidates);
    }

    // Dynamic Search with Pagination and Sorting
    @Operation(summary = "Dynamic Search with Pagination and Sorting")
    @GetMapping("/search")
    public ResponseEntity<Page<Candidate>> searchCandidates(
            @RequestParam(required = false) String course,
            @RequestParam(required = false) String examCenter,
            @RequestParam(required = false) String examName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "candidateId") String sortBy) {
        Page<Candidate> candidates = candidateService.searchCandidates(
                course,
                examCenter,
                examName,
                page,
                size,
                sortBy);
        return ResponseEntity.ok(candidates);
    }
}