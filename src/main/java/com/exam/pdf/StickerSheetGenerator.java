package com.exam.pdf;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import com.exam.entity.Candidate;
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

public class StickerSheetGenerator {

    private static final int COLUMNS = 4;
    private static final int ROWS = 6;
    private static final int STICKERS_PER_PAGE = COLUMNS * ROWS;

    public String generateStickerSheet(List<Candidate> candidates, String examCenter, String roomNumber) {

        String outputDir = "D:\\ExamDate\\pdf\\strickers_Sheet";
        File dir = new File(outputDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String filePath = outputDir + "\\BenchStickers.pdf";

        try {
            Document document = new Document(PageSize.A4, 10, 10, 15, 15);
            PdfWriter.getInstance(document, new FileOutputStream(filePath));
            document.open();

            Font nameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);
            Font rollFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, Color.BLACK);
            Font fallbackFont = FontFactory.getFont(FontFactory.HELVETICA, 7f, Color.DARK_GRAY);

            int totalCandidates = candidates.size();
            int totalPages = (int) Math.ceil((double) totalCandidates / STICKERS_PER_PAGE);
            if (totalPages == 0) totalPages = 1;

            for (int pageIdx = 0; pageIdx < totalPages; pageIdx++) {

                if (pageIdx > 0) {
                    document.newPage();
                }

                PdfPTable table = new PdfPTable(COLUMNS);
                table.setWidthPercentage(100);
                table.getDefaultCell().setBorder(Rectangle.NO_BORDER);
                table.setWidths(new float[]{1f, 1f, 1f, 1f});

                int start = pageIdx * STICKERS_PER_PAGE;
                int end = Math.min(start + STICKERS_PER_PAGE, totalCandidates);

                for (int i = start; i < start + STICKERS_PER_PAGE; i++) {
                    if (i < end) {
                        Candidate candidate = candidates.get(i);
                        table.addCell(createStickerCell(candidate, nameFont, rollFont, fallbackFont));
                    } else {
                        PdfPCell emptyCell = new PdfPCell(new Phrase(""));
                        emptyCell.setBorder(Rectangle.NO_BORDER);
                        emptyCell.setFixedHeight(132f);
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
            throw new RuntimeException("Error: " + e.getMessage());
        }
    }

    private PdfPCell createStickerCell(Candidate candidate, Font nameFont, Font rollFont, Font fallbackFont) {
        PdfPCell outerCell = new PdfPCell();
        outerCell.setBorder(Rectangle.NO_BORDER);
        outerCell.setFixedHeight(132f);
        outerCell.setPadding(2f);
        outerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        outerCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        PdfPTable stickerBox = new PdfPTable(1);
        stickerBox.setWidthPercentage(100);
        stickerBox.getDefaultCell().setBorder(Rectangle.NO_BORDER);

        String cName = candidate.getName() != null ? candidate.getName().toUpperCase() : "CANDIDATE";
        PdfPCell nameCell = new PdfPCell(new Phrase(cName, nameFont));
        nameCell.setBorder(Rectangle.NO_BORDER);
        nameCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        nameCell.setPaddingBottom(3f);
        stickerBox.addCell(nameCell);

        PdfPCell photoCell = new PdfPCell();
        photoCell.setBorder(Rectangle.NO_BORDER);
        photoCell.setFixedHeight(98f);
        photoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        photoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        photoCell.setPadding(0f);

        try {
            Image photo = Image.getInstance(candidate.getPhotoPath());
            photo.scaleAbsolute(80f, 96f);
            photo.setAlignment(Image.ALIGN_CENTER);
            photoCell.addElement(photo);
        } catch (Exception e) {
            Paragraph noPhoto = new Paragraph("NO PHOTO", fallbackFont);
            noPhoto.setAlignment(Element.ALIGN_CENTER);
            photoCell.addElement(noPhoto);
        }
        stickerBox.addCell(photoCell);

        String rollNum = candidate.getRollNumber() != null ? candidate.getRollNumber()
                : (candidate.getHallTicketNo() != null ? candidate.getHallTicketNo() : "-");

        PdfPCell rollCell = new PdfPCell(new Phrase(rollNum, rollFont));
        rollCell.setBorder(Rectangle.NO_BORDER);
        rollCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        rollCell.setPaddingTop(3f);
        stickerBox.addCell(rollCell);

        outerCell.addElement(stickerBox);
        return outerCell;
    }
}