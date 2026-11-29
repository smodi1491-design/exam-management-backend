package com.exam.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.exam.service.CandidateGeneratorService;

//@Component
public class DataLoader implements CommandLineRunner {

    private final CandidateGeneratorService generatorService;

    public DataLoader(CandidateGeneratorService generatorService) {
        this.generatorService = generatorService;
    }

    @Override
    public void run(String... args) throws Exception {

        generatorService.generateCandidates();

    }
}