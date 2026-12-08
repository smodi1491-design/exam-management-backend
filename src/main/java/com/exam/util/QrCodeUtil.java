package com.exam.util;

import java.io.ByteArrayOutputStream;
import java.util.EnumMap;
import java.util.Map;

import com.exam.entity.Candidate;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.Barcode128;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Shared QR code and Barcode128 generators for Admit Card and Bench Sticker PDFs.
 */
public final class QrCodeUtil {

    private QrCodeUtil() {
    }

    /**
     * Builds a structured verification string encoded inside candidate QR codes.
     */
    public static String buildCandidatePayload(Candidate c, String fallbackCenter, String fallbackRoom) {
        String roll = firstNonBlank(c.getRollNumber(), c.getHallTicketNo(), c.getCandidateId());
        String ht = firstNonBlank(c.getHallTicketNo(), roll);
        String name = firstNonBlank(c.getName(), "CANDIDATE");
        String center = firstNonBlank(c.getExamCenter(), fallbackCenter, "Assigned Center");
        String room = firstNonBlank(c.getRoomNumber(), fallbackRoom, "Room-101");
        return String.format("ROLL:%s|HT:%s|NAME:%s|CENTER:%s|ROOM:%s", roll, ht, name, center, room);
    }

    /**
     * Generates a scannable QR code OpenPDF Image.
     */
    public static Image generateQrImage(String content, int sizePx) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return Image.getInstance(out.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Generates a Code-128 1D barcode OpenPDF Image.
     */
    public static Image generateBarcode128(PdfWriter writer, String code, float barHeight, float barWidth) {
        try {
            Barcode128 barcode = new Barcode128();
            barcode.setCode(code != null && !code.isBlank() ? code.trim() : "000000");
            barcode.setBarHeight(barHeight);
            barcode.setX(barWidth);
            return barcode.createImageWithBarcode(writer.getDirectContent(), null, null);
        } catch (Exception e) {
            return null;
        }
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (v != null && !v.isBlank() && !"PENDING".equalsIgnoreCase(v.trim())) {
                return v.trim();
            }
        }
        return "";
    }
}
