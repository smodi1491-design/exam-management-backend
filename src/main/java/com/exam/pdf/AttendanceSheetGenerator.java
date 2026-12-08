package com.exam.pdf;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import com.exam.entity.Candidate;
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

public class AttendanceSheetGenerator {

    private static final int CANDIDATES_PER_PAGE = 6;

    public String generateAttendanceSheet(List<Candidate> candidates, String examCenter, String roomNumber) {

        String outputDir = StoragePathUtil.getAttendancePdfDir();
        String filePath = outputDir + File.separator + "AttendanceSheet.pdf";

        try {
            Document document = new Document(PageSize.A4, 15, 15, 15, 15);
            PdfWriter.getInstance(document, new FileOutputStream(filePath));
            document.open();

            Font fHeaderTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.BLACK);
            Font fHeaderSub = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8f, Color.BLACK);
            Font fHeaderMeta = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
            Font fColHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.BLACK);
            Font fLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.8f, Color.BLACK);
            Font fValue = FontFactory.getFont(FontFactory.HELVETICA, 7f, Color.BLACK);
            Font fRoll = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.BLACK);
            Font fSignLabel = FontFactory.getFont(FontFactory.HELVETICA, 6.2f, Color.DARK_GRAY);
            Font fFooter = FontFactory.getFont(FontFactory.HELVETICA, 7f, Color.BLACK);
            Font fFooterBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);

            int totalCandidates = candidates.size();
            int totalPages = (int) Math.ceil((double) totalCandidates / CANDIDATES_PER_PAGE);
            if (totalPages == 0) totalPages = 1;

            for (int pageIdx = 0; pageIdx < totalPages; pageIdx++) {

                if (pageIdx > 0) {
                    document.newPage();
                }

                PdfPTable topHeader = new PdfPTable(2);
                topHeader.setWidthPercentage(100);
                topHeader.setWidths(new float[]{8f, 2f});

                String examDateStr = (!candidates.isEmpty() && candidates.get(0).getExamDate() != null)
                        ? candidates.get(0).getExamDate() : "12-07-2026";
                String examTimeStr = (!candidates.isEmpty() && candidates.get(0).getExamTime() != null)
                        ? candidates.get(0).getExamTime() : "11:00 AM TO 01:00 PM";

                Paragraph pTitle = new Paragraph("GOVERNMENT RECRUITMENT EXAMINATION - ATTENDANCE SHEET (" + examDateStr + " - " + examTimeStr + ")", fHeaderTitle);
                Paragraph pExamName = new Paragraph("RECRUITMENT FOR POLICE SUB-INSPECTOR / EXECUTIVE POSTS", fHeaderSub);

                PdfPCell leftHeaderCell = new PdfPCell();
                leftHeaderCell.setBorder(Rectangle.NO_BORDER);
                leftHeaderCell.addElement(pTitle);
                leftHeaderCell.addElement(pExamName);
                topHeader.addCell(leftHeaderCell);

                PdfPCell rightPageCell = new PdfPCell(new Phrase("Page " + (pageIdx + 1) + " of " + totalPages, fHeaderMeta));
                rightPageCell.setBorder(Rectangle.NO_BORDER);
                rightPageCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                topHeader.addCell(rightPageCell);

                document.add(topHeader);

                String centerCodeStr = (!candidates.isEmpty() && candidates.get(0).getCenterCode() != null)
                        ? candidates.get(0).getCenterCode() : "CEN1001";

                PdfPTable centerBar = new PdfPTable(2);
                centerBar.setWidthPercentage(100);
                centerBar.setWidths(new float[]{7f, 3f});
                centerBar.setSpacingAfter(4f);

                PdfPCell centerNameCell = new PdfPCell(new Phrase("Centre: " + centerCodeStr + " - " + (examCenter != null ? examCenter : "Main Center"), fHeaderMeta));
                centerNameCell.setBorder(Rectangle.NO_BORDER);
                centerBar.addCell(centerNameCell);

                PdfPCell roomCell = new PdfPCell(new Phrase("Room: " + (roomNumber != null ? roomNumber : "Room-101"), fHeaderMeta));
                roomCell.setBorder(Rectangle.NO_BORDER);
                roomCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                centerBar.addCell(roomCell);

                document.add(centerBar);

                PdfPTable mainTable = new PdfPTable(2);
                mainTable.setWidthPercentage(100);
                mainTable.setWidths(new float[]{1.8f, 8.2f});

                PdfPCell h1 = new PdfPCell(new Phrase("Candidate's Photo", fColHeader));
                h1.setHorizontalAlignment(Element.ALIGN_CENTER);
                h1.setPadding(3f);
                mainTable.addCell(h1);

                PdfPCell h2 = new PdfPCell(new Phrase("Candidate's Details", fColHeader));
                h2.setHorizontalAlignment(Element.ALIGN_CENTER);
                h2.setPadding(3f);
                mainTable.addCell(h2);

                int start = pageIdx * CANDIDATES_PER_PAGE;
                int end = Math.min(start + CANDIDATES_PER_PAGE, totalCandidates);

                for (int i = start; i < end; i++) {
                    Candidate c = candidates.get(i);

                    PdfPCell photoCell = new PdfPCell();
                    photoCell.setFixedHeight(105f);
                    photoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    photoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    photoCell.setPadding(2f);

                    try {
                        Image photo = StoragePathUtil.loadImageForPdf(c.getPhotoData(), c.getPhotoPath(), StoragePathUtil.getPhotoDir());
                        if (photo != null) {
                            photo.scaleAbsolute(70f, 92f);
                            photo.setAlignment(Image.ALIGN_CENTER);
                            photoCell.addElement(photo);
                        } else {
                            Paragraph noPhoto = new Paragraph("NO PHOTO", fLabel);
                            noPhoto.setAlignment(Element.ALIGN_CENTER);
                            photoCell.addElement(noPhoto);
                        }
                    } catch (Exception e) {
                        Paragraph noPhoto = new Paragraph("NO PHOTO", fLabel);
                        noPhoto.setAlignment(Element.ALIGN_CENTER);
                        photoCell.addElement(noPhoto);
                    }
                    mainTable.addCell(photoCell);

                    PdfPCell detailContainerCell = new PdfPCell();
                    detailContainerCell.setPadding(2f);

                    PdfPTable innerTable = new PdfPTable(1);
                    innerTable.setWidthPercentage(100);

                    // Digit boxes + Roll number
                    PdfPTable row1 = new PdfPTable(3);
                    row1.setWidthPercentage(100);
                    row1.setWidths(new float[]{2.5f, 3.5f, 4f});

                    PdfPCell qbLabelCell = new PdfPCell(new Phrase("Question Booklet No:", fLabel));
                    qbLabelCell.setBorder(Rectangle.NO_BORDER);
                    qbLabelCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    row1.addCell(qbLabelCell);

                    PdfPTable digitGrid = new PdfPTable(7);
                    digitGrid.setWidthPercentage(100);
                    for (int b = 0; b < 7; b++) {
                        PdfPCell box = new PdfPCell(new Phrase(" ", fLabel));
                        box.setFixedHeight(10f);
                        box.setBorder(Rectangle.BOX);
                        box.setBorderWidth(0.7f);
                        digitGrid.addCell(box);
                    }
                    PdfPCell digitWrapper = new PdfPCell(digitGrid);
                    digitWrapper.setBorder(Rectangle.NO_BORDER);
                    digitWrapper.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    row1.addCell(digitWrapper);

                    String rollVal = c.getRollNumber() != null ? c.getRollNumber() : c.getHallTicketNo();
                    Paragraph pRoll = new Paragraph();
                    pRoll.add(new Phrase("Roll No:  ", fLabel));
                    pRoll.add(new Phrase(rollVal != null ? rollVal : "3416010001", fRoll));
                    PdfPCell rollCell = new PdfPCell(pRoll);
                    rollCell.setBorder(Rectangle.NO_BORDER);
                    rollCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    rollCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    row1.addCell(rollCell);

                    PdfPCell row1Cell = new PdfPCell(row1);
                    row1Cell.setBorder(Rectangle.NO_BORDER);
                    innerTable.addCell(row1Cell);

                    // Personal info
                    PdfPTable metaRow = new PdfPTable(2);
                    metaRow.setWidthPercentage(100);
                    metaRow.setWidths(new float[]{5.5f, 4.5f});

                    Paragraph pMetaLeft = new Paragraph();
                    pMetaLeft.setLeading(8.5f);
                    pMetaLeft.add(new Phrase("Name : ", fLabel));
                    pMetaLeft.add(new Phrase((c.getName() != null ? c.getName().toUpperCase() : "") + "\n", fValue));
                    pMetaLeft.add(new Phrase("F/H : ", fLabel));
                    pMetaLeft.add(new Phrase((c.getFatherName() != null ? c.getFatherName().toUpperCase() : "N/A") + "\n", fValue));
                    pMetaLeft.add(new Phrase("Identification Mark : ", fLabel));
                    pMetaLeft.add(new Phrase("A MOLE / MARK ON FACE", fValue));

                    PdfPCell leftMetaCell = new PdfPCell(pMetaLeft);
                    leftMetaCell.setBorder(Rectangle.NO_BORDER);
                    metaRow.addCell(leftMetaCell);

                    Paragraph pMetaRight = new Paragraph();
                    pMetaRight.setLeading(8.5f);
                    pMetaRight.add(new Phrase("ID Card : ", fLabel));
                    pMetaRight.add(new Phrase("[ID Verified]", fValue));

                    PdfPCell rightMetaCell = new PdfPCell(pMetaRight);
                    rightMetaCell.setBorder(Rectangle.NO_BORDER);
                    metaRow.addCell(rightMetaCell);

                    PdfPCell metaWrapper = new PdfPCell(metaRow);
                    metaWrapper.setBorder(Rectangle.NO_BORDER);
                    innerTable.addCell(metaWrapper);

                    // Signature block
                    PdfPTable sigTable = new PdfPTable(2);
                    sigTable.setWidthPercentage(100);
                    sigTable.setWidths(new float[]{5f, 5f});
                    sigTable.setSpacingBefore(2f);

                    // English
                    PdfPTable engSigBlock = new PdfPTable(1);
                    engSigBlock.setWidthPercentage(100);

                    PdfPCell sampleSigEng = new PdfPCell();
                    sampleSigEng.setFixedHeight(22f);
                    sampleSigEng.setBorder(Rectangle.BOX);
                    sampleSigEng.setBorderWidth(0.5f);
                    sampleSigEng.setHorizontalAlignment(Element.ALIGN_CENTER);
                    sampleSigEng.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    try {
                        Image sigImg = StoragePathUtil.loadImageForPdf(c.getSignatureData(), c.getSignaturePath(), StoragePathUtil.getSignatureDir());
                        if (sigImg != null) {
                            sigImg.scaleAbsolute(70f, 18f);
                            sigImg.setAlignment(Image.ALIGN_CENTER);
                            sampleSigEng.addElement(sigImg);
                        } else {
                            Paragraph pSample = new Paragraph(c.getName(), fSignLabel);
                            pSample.setAlignment(Element.ALIGN_CENTER);
                            sampleSigEng.addElement(pSample);
                        }
                    } catch (Exception e) {
                        Paragraph pSample = new Paragraph(c.getName(), fSignLabel);
                        pSample.setAlignment(Element.ALIGN_CENTER);
                        sampleSigEng.addElement(pSample);
                    }
                    engSigBlock.addCell(sampleSigEng);

                    PdfPCell liveSignBoxEng = new PdfPCell();
                    liveSignBoxEng.setFixedHeight(22f);
                    liveSignBoxEng.setBorder(Rectangle.BOX);
                    liveSignBoxEng.setBorderWidth(0.6f);
                    engSigBlock.addCell(liveSignBoxEng);

                    PdfPCell labelEngCell = new PdfPCell(new Phrase("Sign in English", fSignLabel));
                    labelEngCell.setBorder(Rectangle.NO_BORDER);
                    labelEngCell.setPaddingTop(1f);
                    engSigBlock.addCell(labelEngCell);

                    PdfPCell engColCell = new PdfPCell(engSigBlock);
                    engColCell.setBorder(Rectangle.NO_BORDER);
                    engColCell.setPaddingRight(3f);
                    sigTable.addCell(engColCell);

                    // Hindi
                    PdfPTable hindiSigBlock = new PdfPTable(1);
                    hindiSigBlock.setWidthPercentage(100);

                    PdfPCell sampleSigHindi = new PdfPCell();
                    sampleSigHindi.setFixedHeight(22f);
                    sampleSigHindi.setBorder(Rectangle.BOX);
                    sampleSigHindi.setBorderWidth(0.5f);
                    sampleSigHindi.setHorizontalAlignment(Element.ALIGN_CENTER);
                    sampleSigHindi.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    try {
                        Image sigImg = StoragePathUtil.loadImageForPdf(c.getSignatureData(), c.getSignaturePath(), StoragePathUtil.getSignatureDir());
                        if (sigImg != null) {
                            sigImg.scaleAbsolute(70f, 18f);
                            sigImg.setAlignment(Image.ALIGN_CENTER);
                            sampleSigHindi.addElement(sigImg);
                        } else {
                            Paragraph pSampleH = new Paragraph(c.getName(), fSignLabel);
                            pSampleH.setAlignment(Element.ALIGN_CENTER);
                            sampleSigHindi.addElement(pSampleH);
                        }
                    } catch (Exception e) {
                        Paragraph pSampleH = new Paragraph(c.getName(), fSignLabel);
                        pSampleH.setAlignment(Element.ALIGN_CENTER);
                        sampleSigHindi.addElement(pSampleH);
                    }
                    hindiSigBlock.addCell(sampleSigHindi);

                    PdfPCell liveSignBoxHindi = new PdfPCell();
                    liveSignBoxHindi.setFixedHeight(22f);
                    liveSignBoxHindi.setBorder(Rectangle.BOX);
                    liveSignBoxHindi.setBorderWidth(0.6f);
                    hindiSigBlock.addCell(liveSignBoxHindi);

                    PdfPCell labelHindiCell = new PdfPCell(new Phrase("Sign in Hindi", fSignLabel));
                    labelHindiCell.setBorder(Rectangle.NO_BORDER);
                    labelHindiCell.setPaddingTop(1f);
                    hindiSigBlock.addCell(labelHindiCell);

                    PdfPCell hindiColCell = new PdfPCell(hindiSigBlock);
                    hindiColCell.setBorder(Rectangle.NO_BORDER);
                    hindiColCell.setPaddingLeft(3f);
                    sigTable.addCell(hindiColCell);

                    PdfPCell sigWrapper = new PdfPCell(sigTable);
                    sigWrapper.setBorder(Rectangle.NO_BORDER);
                    innerTable.addCell(sigWrapper);

                    detailContainerCell.addElement(innerTable);
                    mainTable.addCell(detailContainerCell);
                }

                document.add(mainTable);

                // Footer
                PdfPTable bottomFooter = new PdfPTable(4);
                bottomFooter.setWidthPercentage(100);
                bottomFooter.setWidths(new float[]{2f, 2f, 3.5f, 2.5f});
                bottomFooter.setSpacingBefore(4f);

                PdfPCell presCell = new PdfPCell(new Phrase("Total Present [       ]", fFooterBold));
                presCell.setBorder(Rectangle.NO_BORDER);
                bottomFooter.addCell(presCell);

                PdfPCell absCell = new PdfPCell(new Phrase("Total Absent [       ]", fFooterBold));
                absCell.setBorder(Rectangle.NO_BORDER);
                bottomFooter.addCell(absCell);

                PdfPCell invNameCell = new PdfPCell(new Phrase("Invigilator's Name : ____________________", fFooter));
                invNameCell.setBorder(Rectangle.NO_BORDER);
                bottomFooter.addCell(invNameCell);

                PdfPCell invSignCell = new PdfPCell(new Phrase("Invigilator's Signature: _____________", fFooter));
                invSignCell.setBorder(Rectangle.NO_BORDER);
                invSignCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                bottomFooter.addCell(invSignCell);

                document.add(bottomFooter);

                PdfPTable subBottom = new PdfPTable(2);
                subBottom.setWidthPercentage(100);
                subBottom.setWidths(new float[]{7f, 3f});
                subBottom.setSpacingBefore(2f);

                PdfPCell copyCell = new PdfPCell(new Phrase("All Rights Reserved. Examination Authority.", fSignLabel));
                copyCell.setBorder(Rectangle.NO_BORDER);
                subBottom.addCell(copyCell);

                PdfPCell sheetNoCell = new PdfPCell(new Phrase("Sheet No: " + (pageIdx + 1), fFooterBold));
                sheetNoCell.setBorder(Rectangle.NO_BORDER);
                sheetNoCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                subBottom.addCell(sheetNoCell);

                document.add(subBottom);
            }

            document.close();
            System.out.println("Saved Attendance Sheet to: " + filePath);
            return filePath;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error: " + e.getMessage());
        }
    }
}