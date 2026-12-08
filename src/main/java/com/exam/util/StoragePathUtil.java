package com.exam.util;

import java.io.File;

import com.lowagie.text.Image;

/**
 * Cross-platform storage path resolver and PDF image loader.
 * Uses D:\ExamDate on Windows only when it already exists; otherwise falls back
 * to a portable temp/application directory so Linux/Render deployments work safely.
 */
public final class StoragePathUtil {

    private StoragePathUtil() {
    }

    /**
     * Resolves the root working storage directory.
     */
    public static String getBaseDir() {
        String configured = System.getenv("APP_STORAGE_DIR");
        if (configured != null && !configured.trim().isEmpty()) {
            return configured.trim();
        }
        File legacyWinDir = new File("D:\\ExamDate");
        if (legacyWinDir.exists() && legacyWinDir.isDirectory()) {
            return legacyWinDir.getAbsolutePath();
        }
        return System.getProperty("java.io.tmpdir") + File.separator + "exam-management";
    }

    public static String getPhotoDir() {
        return ensureDir(getBaseDir() + File.separator + "photo");
    }

    public static String getSignatureDir() {
        return ensureDir(getBaseDir() + File.separator + "signature");
    }

    public static String getCertificateDir() {
        return ensureDir(getBaseDir() + File.separator + "certificates");
    }

    public static String getAadhaarCardDir() {
        return ensureDir(getBaseDir() + File.separator + "aadhaar");
    }

    public static String getThumbPhotoDir() {
        return ensureDir(getBaseDir() + File.separator + "biometric_thumb");
    }

    public static String getAdmitCardPdfDir() {
        return ensureDir(getBaseDir() + File.separator + "pdf" + File.separator + "Admit_Cards");
    }

    public static String getAttendancePdfDir() {
        return ensureDir(getBaseDir() + File.separator + "pdf" + File.separator + "Attendance_Sheet");
    }

    public static String getStickerPdfDir() {
        return ensureDir(getBaseDir() + File.separator + "pdf" + File.separator + "strickers_Sheet");
    }

    public static String getLogoDir() {
        return getBaseDir() + File.separator + "logo";
    }

    private static String ensureDir(String path) {
        File dir = new File(path);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir.getAbsolutePath();
    }

    /**
     * Loads an OpenPDF Image from database bytes first, then falls back to disk paths.
     */
    public static Image loadImageForPdf(byte[] dbBytes, String dbPath, String... fallbackDirs) {
        if (dbBytes != null && dbBytes.length > 0) {
            try {
                return Image.getInstance(dbBytes);
            } catch (Exception ignored) {
            }
        }
        File file = resolveFile(dbPath, fallbackDirs);
        if (file != null && file.exists()) {
            try {
                return Image.getInstance(file.getAbsolutePath());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * Resolves an image or document file from its stored path or fallback directories.
     */
    public static File resolveFile(String dbPath, String... fallbackDirs) {
        if (dbPath == null || dbPath.trim().isEmpty()) {
            return null;
        }
        File direct = new File(dbPath.trim().replace("/", File.separator).replace("\\", File.separator));
        if (direct.exists()) {
            return direct;
        }
        String fileName = direct.getName();
        if (fallbackDirs != null) {
            for (String dir : fallbackDirs) {
                if (dir == null || dir.isBlank()) continue;
                File candidate = new File(dir, fileName);
                if (candidate.exists()) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
