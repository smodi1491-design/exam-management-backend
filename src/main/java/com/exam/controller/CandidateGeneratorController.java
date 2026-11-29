package com.exam.controller;

import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.exam.service.CandidateGeneratorService;

@RestController
public class CandidateGeneratorController {

    @Autowired
    private CandidateGeneratorService generatorService;

    private final AtomicBoolean generated = new AtomicBoolean(false);

    @GetMapping("/generate")
    public String generateCandidates() {

        if (!generated.compareAndSet(false, true)) {
            return "Candidates are already generated. Restart the application if you want to generate again.";
        }

        System.out.println(">>>>>>>> /generate called");

        generatorService.generateCandidates();

        System.out.println("<<<<<<<< Generation completed");

        return "Candidate Generation Completed Successfully";
    }
}