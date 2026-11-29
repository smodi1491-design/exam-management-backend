package com.exam.image;

import java.io.File;

public interface ImageService {

    File getPhoto(String gender, String registrationNo);

    File getSignature(String registrationNo);

}