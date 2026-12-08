package com.exam.pdf;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import com.exam.entity.Candidate;
import com.exam.util.QrCodeUtil;
import com.exam.util.StoragePathUtil;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Generates printable A4 bench stickers containing Roll Number, Candidate Name,
 * Photo, QR Code, Barcode, Room Number, and Exam Center.
 */
public class StickerSheetGenerator {

    private static final int COLUMNS = 3;
    private static final int ROWS = 5;
    private static final int STICKERS_PER_PAGE = COLUMNS * ROWS;

    public String generateStickerSheet(List<Candidate> candidates, String examCenter, String roomNumber) {

        String outputDir = StoragePathUtil.getStickerPdfDir();
        String filePath = outputDir + File.separator + "BenchStickers.pdf";

        try {
            Document document = new Document(PageSize.A4, 12, 12, 14, 14);
            PdfWriter writer = PdfWriter.getInstance(document, new FileOutputStream(filePath));
            document.open();

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.2f, new Color(13, 71, 161));
            Font nameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.2f, Color.BLACK);
            Font rollFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, new Color(183, 28, 28));
            Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 6.0f, Color.DARK_GRAY);

            int totalCandidates = candidates.size();
            int totalPages = (int) Math.ceil((double) totalCandidates / STICKERS_PER_PAGE);
            if (totalPages == 0) totalPages = 1;

            for (int pageIdx = 0; pageIdx < totalPages; pageIdx++) {

                if (pageIdx > 0) {
                    document.newPage();
                }

                PdfPTable table = new PdfPTable(COLUMNS);
                table.setWidthPercentage(100);
                table.setWidths(new float[]{1f, 1f, 1f});

                int start = pageIdx * STICKERS_PER_PAGE;
                int end = Math.min(start + STICKERS_PER_PAGE, totalCandidates);

                for (int i = start; i < start + STICKERS_PER_PAGE; i++) {
                    if (i < end) {
                        Candidate candidate = candidates.get(i);
                        table.addCell(createStickerCell(
                                candidate, writer, examCenter, roomNumber,
                                headerFont, nameFont, rollFont, metaFont));
                    } else {
                        PdfPCell emptyCell = new PdfPCell(new Phrase(""));
                        emptyCell.setBorder(Rectangle.NO_BORDER);
                        emptyCell.setFixedHeight(156f);
                        table.addCell(emptyCell);
                    }
                }

                document.add(table);
            }

            document.close();
            System.out.println("Saved Bench Stickers to: " + filePath);
            return filePath;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error generating stickers: " + e.getMessage());
        }
    }

    private PdfPCell createStickerCell(
            Candidate candidate,
            PdfWriter writer,
            String defaultCenter,
            String defaultRoom,
            Font headerFont,
            Font nameFont,
            Font rollFont,
            Font metaFont) {

        PdfPCell outerCell = new PdfPCell();
        outerCell.setBorder(Rectangle.NO_BORDER);
        outerCell.setFixedHeight(156f);
        outerCell.setPadding(3f);

        PdfPTable stickerCard = new PdfPTable(1);
        stickerCard.setWidthPercentage(100);

        // 1. Center & Room Header
        String centerName = nonBlank(candidate.getExamCenter(), defaultCenter, "Exam Center");
        if (centerName.length() > 28) {
            centerName = centerName.substring(0, 26) + "..";
        }
        String roomName = nonBlank(candidate.getRoomNumber(), defaultRoom, "Room-101");

        PdfPCell topCell = new PdfPCell(new Phrase(centerName + " | " + roomName, headerFont));
        topCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        topCell.setBackgroundColor(new Color(240, 247, 255));
        topCell.setBorderColor(new Color(144, 202, 249));
        topCell.setPadding(3f);
        stickerCard.addCell(topCell);

        // 2. Middle Row: Photo (left) + Name/Roll/QR (right)
        PdfPTable midTable = new PdfPTable(2);
        midTable.setWidthPercentage(100);
        try {
            midTable.setWidths(new float[]{36f, 64f});
        } catch (Exception ignored) {
        }

        PdfPCell photoCell = new PdfPCell();
        photoCell.setBorder(Rectangle.NO_BORDER);
        photoCell.setFixedHeight(64f);
        photoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        photoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        photoCell.setPadding(2f);

        Image photo = StoragePathUtil.loadImageForPdf(candidate.getPhotoData(), candidate.getPhotoPath(), StoragePathUtil.getPhotoDir());
        if (photo != null) {
            photo.scaleAbsolute(46f, 56f);
            photo.setAlignment(Image.ALIGN_CENTER);
            photoCell.addElement(photo);
        } else {
            Paragraph noPhoto = new Paragraph("NO PHOTO", metaFont);
            noPhoto.setAlignment(Element.ALIGN_CENTER);
            photoCell.addElement(noPhoto);
        }
        midTable.addCell(photoCell);

        PdfPCell infoCell = new PdfPCell();
        infoCell.setBorder(Rectangle.NO_BORDER);
        infoCell.setPadding(2f);
        infoCell.setHorizontalAlignment(Element.ALIGN_CENTER);

        String cName = nonBlank(candidate.getName(), "CANDIDATE").toUpperCase();
        if (cName.length() > 22) {
            cName = cName.substring(0, 20) + "..";
        }
        String rollNum = nonBlank(candidate.getRollNumber(), candidate.getHallTicketNo(), candidate.getCandidateId());

        Paragraph pRoll = new Paragraph(rollNum, rollFont);
        pRoll.setAlignment(Element.ALIGN_CENTER);
        infoCell.addElement(pRoll);

        Paragraph pName = new Paragraph(cName, nameFont);
        pName.setAlignment(Element.ALIGN_CENTER);
        infoCell.addElement(pName);

        String qrPayload = QrCodeUtil.buildCandidatePayload(candidate, defaultCenter, defaultRoom);
        Image qrImg = QrCodeUtil.generateQrImage(qrPayload, 52);
        if (qrImg != null) {
            qrImg.scaleAbsolute(34f, 34f);
            qrImg.setAlignment(Image.ALIGN_CENTER);
            infoCell.addElement(qrImg);
        }
        midTable.addCell(infoCell);

        PdfPCell midWrapper = new PdfPCell(midTable);
        midWrapper.setBorderColor(new Color(144, 202, 249));
        midWrapper.setBorderWidthTop(0f);
        midWrapper.setBorderWidthBottom(0f);
        midWrapper.setPadding(2f);
        stickerCard.addCell(midWrapper);

        // 3. Bottom Row: 1D Code-128 Barcode
        PdfPCell barcodeCell = new PdfPCell();
        barcodeCell.setBorderColor(new Color(144, 202, 249));
        barcodeCell.setBorderWidthTop(0f);
        barcodeCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        barcodeCell.setPaddingTop(1f);
        barcodeCell.setPaddingBottom(3f);

        Image barcodeImg = QrCodeUtil.generateBarcode128(writer, rollNum, 18f, 0.8f);
        if (barcodeImg != null) {
            barcodeImg.setAlignment(Image.ALIGN_CENTER);
            barcodeCell.addElement(barcodeImg);
        } else {
            Paragraph pBar = new Paragraph(rollNum, metaFont);
            pBar.setAlignment(Element.ALIGN_CENTER);
            barcodeCell.addElement(pBar);
        }
        stickerCard.addCell(barcodeCell);

        outerCell.addElement(stickerCard);
        return outerCell;
    }

    private String nonBlank(String... values) {
        if (values == null) return "-";
        for (String v : values) {
            if (v != null && !v.isBlank() && !"PENDING".equalsIgnoreCase(v.trim())) {
                return v.trim();
            }
        }
        return "-";
    }
}
