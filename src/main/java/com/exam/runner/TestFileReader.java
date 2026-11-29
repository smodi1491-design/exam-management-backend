package com.exam.runner;

import java.io.File;
import java.util.List;

import com.exam.utility.FileReaderUtil;

public class TestFileReader {

    public static void main(String[] args) {

        String malePath = "D:\\ExamDate\\male_photos";
        String femalePath = "D:\\ExamDate\\female_photos";
        String signPath = "D:\\ExamDate\\MixedSignatures";

        List<File> malePhotos = FileReaderUtil.getFiles(malePath);
        List<File> femalePhotos = FileReaderUtil.getFiles(femalePath);
        List<File> signatures = FileReaderUtil.getFiles(signPath);

        System.out.println("Male Photos : " + malePhotos.size());
        System.out.println("Female Photos : " + femalePhotos.size());
        System.out.println("Mixed Signatures : " + signatures.size());

    }
}