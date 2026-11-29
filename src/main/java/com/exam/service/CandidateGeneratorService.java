package com.exam.service;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.exam.entity.Candidate;
import com.exam.repository.CandidateRepository;

@Service
public class CandidateGeneratorService {

    @Autowired
    private CandidateRepository repository;

    private final Random random = new Random();

    private final List<String> maleNames = Arrays.asList(
            "Rahul Kumar", "Amit Kumar", "Ravi Kumar", "Suresh Kumar",
            "Ramesh Kumar", "Vijay Kumar", "Rajesh Kumar", "Arjun Kumar",
            "Kiran Kumar", "Manoj Kumar"
    );

    private final List<String> femaleNames = Arrays.asList(
            "Priya Kumari", "Pooja Kumari", "Anjali Kumari", "Neha Kumari",
            "Kavya Kumari", "Divya Kumari", "Sneha Kumari", "Asha Kumari",
            "Swathi Kumari", "Deepika Kumari"
    );

    public void generateCandidates() {

    	System.out.println("======== generateCandidates() Started ========");
    	
        String maleFolder = "D:\\ExamDate\\male_photos";
        String femaleFolder = "D:\\ExamDate\\female_photos";
        String signatureFolder = "D:\\ExamDate\\MixedSignatures";

        File[] malePhotos = new File(maleFolder).listFiles();
        File[] femalePhotos = new File(femaleFolder).listFiles();
        File[] signatures = new File(signatureFolder).listFiles();

        if (malePhotos == null || femalePhotos == null || signatures == null) {
            System.out.println("Folder not found.");
            return;
        }

        int signIndex = 0;

        // ===========================
        // Generate Male Candidates
        // ===========================
        for (File photo : malePhotos) {

            Candidate c = new Candidate();

            c.setHallTicketNo("HT" + (100000 + random.nextInt(900000)));
            c.setRegistrationNo("REG" + (100000000 + random.nextInt(900000000)));

            c.setName(maleNames.get(random.nextInt(maleNames.size())));
            c.setGender("Male");

            c.setDateOfBirth("16-07-1998");
            c.setCategory("UR");

            c.setEmail("male" + random.nextInt(999999) + "@gmail.com");
            c.setMobile("9" + String.format("%09d", random.nextInt(1000000000)));

            c.setCourse("Java Full Stack");
            c.setExamName("Java Exam");
            c.setExamDate("15-08-2026");
            c.setExamCenter("Hyderabad");

            c.setReportingTime("07:30 AM");
            c.setExamTime("09:00 AM - 10:00 AM");
            c.setExamShift("Morning");

            c.setCandidateAddress(
                    "Hyderabad, Telangana, India");

            c.setPhotoPath(photo.getAbsolutePath());
            c.setSignaturePath(signatures[signIndex % signatures.length].getAbsolutePath());

            repository.save(c);

            signIndex++;
        }

        // ===========================
        // Generate Female Candidates
        // ===========================
        for (File photo : femalePhotos) {

            Candidate c = new Candidate();

            c.setHallTicketNo("HT" + (100000 + random.nextInt(900000)));
            c.setRegistrationNo("REG" + (100000000 + random.nextInt(900000000)));

            c.setName(femaleNames.get(random.nextInt(femaleNames.size())));
            c.setGender("Female");

            c.setDateOfBirth("20-05-1999");
            c.setCategory("UR");

            c.setEmail("female" + random.nextInt(999999) + "@gmail.com");
            c.setMobile("8" + String.format("%09d", random.nextInt(1000000000)));

            c.setCourse("Java Full Stack");
            c.setExamName("Java Exam");
            c.setExamDate("15-08-2026");
            c.setExamCenter("Hyderabad");

            c.setReportingTime("07:30 AM");
            c.setExamTime("09:00 AM - 10:00 AM");
            c.setExamShift("Morning");

            c.setCandidateAddress(
                    "Hyderabad, Telangana, India");

            c.setPhotoPath(photo.getAbsolutePath());
            c.setSignaturePath(signatures[signIndex % signatures.length].getAbsolutePath());

            repository.save(c);

            signIndex++;
        }

        System.out.println("====================================");
        System.out.println("Male Candidates   : " + malePhotos.length);
        System.out.println("Female Candidates : " + femalePhotos.length);
        System.out.println("Total Candidates  : " + (malePhotos.length + femalePhotos.length));
        System.out.println("====================================");
        System.out.println("Candidates Generated Successfully");
    }
}