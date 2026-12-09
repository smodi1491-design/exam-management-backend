package com.exam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ExamManagementSystemApplication {

    public static void main(String[] args) {
        if (System.getProperty("os.name", "").toLowerCase().contains("win")
                && System.getProperty("javax.net.ssl.trustStoreType") == null) {
            System.setProperty("javax.net.ssl.trustStoreType", "Windows-ROOT");
        }
        SpringApplication.run(ExamManagementSystemApplication.class, args);
    }
}