package com.exam.utility;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FileReaderUtil {

    public static List<File> getFiles(String folderPath) {

        List<File> files = new ArrayList<>();

        File folder = new File(folderPath);

        if (folder.exists() && folder.isDirectory()) {

            File[] fileList = folder.listFiles();

            if (fileList != null) {

                for (File file : fileList) {

                    if (file.isFile()) {
                        files.add(file);
                    }

                }

            }

        }

        return files;
    }

}