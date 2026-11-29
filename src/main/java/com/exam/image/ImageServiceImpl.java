package com.exam.image;

import java.io.File;

import org.springframework.stereotype.Service;

@Service
public class ImageServiceImpl implements ImageService {

    private static final String MALE_FOLDER = "D:/ExamDate/male_photos/";
    private static final String FEMALE_FOLDER = "D:/ExamDate/female_photos/";
    private static final String SIGNATURE_FOLDER = "D:/ExamDate/MixedSignatures/";

    @Override
    public File getPhoto(String gender, String registrationNo) {

        String folder = gender.equalsIgnoreCase("Male")
                ? MALE_FOLDER
                : FEMALE_FOLDER;

        return new File(folder + registrationNo + "_photo.jpg");
    }

    @Override
    public File getSignature(String registrationNo) {

        File file = new File(SIGNATURE_FOLDER + registrationNo + "_sig1.jpg");

        return file;
    }
}