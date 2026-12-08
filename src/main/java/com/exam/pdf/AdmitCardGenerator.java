package com.exam.pdf;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

import com.exam.entity.Candidate;
import com.exam.util.HallTicketGenerator;
import com.exam.util.QrCodeUtil;
import com.exam.util.StoragePathUtil;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

public class AdmitCardGenerator {

    public String generateAdmitCard(Candidate candidate) {
        if (candidate == null) return null;

        String outputDir = StoragePathUtil.getAdmitCardPdfDir();
        String logoDir = StoragePathUtil.getLogoDir();

        String roll = (candidate.getRollNumber() != null && !candidate.getRollNumber().trim().isEmpty())
                ? candidate.getRollNumber().trim()
                : (candidate.getHallTicketNo() != null ? candidate.getHallTicketNo().trim() : candidate.getCandidateId());

        String filePath = outputDir + File.separator + roll + "_AdmitCard.pdf";

        try {
            Document document = new Document(PageSize.A4, 25, 25, 20, 20);
            PdfWriter writer = PdfWriter.getInstance(document, new FileOutputStream(filePath));
            document.open();

            // Outer Page Border
            Rectangle border = new Rectangle(
                    document.left() - 5,
                    document.bottom() - 5,
                    document.right() + 5,
                    document.top() + 5);
            border.setBorder(Rectangle.BOX);
            border.setBorderWidth(1.5f);
            document.add(border);

            // Fonts
            Font headerSmall = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            Font titleRed = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new java.awt.Color(139, 0, 0));
            Font subTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f);
            Font admitCardTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new java.awt.Color(0, 51, 204));
            Font thFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f);
            Font tdFont = FontFactory.getFont(FontFactory.HELVETICA, 7.5f);
            Font secFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f);
            Font instrHeadFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f);
            Font instrFont = FontFactory.getFont(FontFactory.HELVETICA, 6.8f);

            // --- 1. HEADER SECTION (india.png + Center Titles + bsf_logo.png) ---
            PdfPTable headerTable = new PdfPTable(3);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{15f, 70f, 15f});

            // Left Logo (india.png)
            PdfPCell leftLogoCell = new PdfPCell();
            leftLogoCell.setBorder(Rectangle.NO_BORDER);
            leftLogoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            leftLogoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            try {
                Image emblem = loadLogoImage(logoDir, "india");
                if (emblem != null) {
                    emblem.scaleToFit(50, 55);
                    emblem.setAlignment(Image.ALIGN_CENTER);
                    leftLogoCell.addElement(emblem);
                }
            } catch (Exception ignored) {}
            headerTable.addCell(leftLogoCell);

            // Center Titles
            PdfPCell centerTitleCell = new PdfPCell();
            centerTitleCell.setBorder(Rectangle.NO_BORDER);
            centerTitleCell.setHorizontalAlignment(Element.ALIGN_CENTER);

            Paragraph p1 = new Paragraph("Government of India\nMINISTRY OF HOME AFFAIRS", headerSmall);
            p1.setAlignment(Element.ALIGN_CENTER);
            centerTitleCell.addElement(p1);

            Paragraph p2 = new Paragraph("DIRECTORATE GENERAL BORDER SECURITY FORCE", titleRed);
            p2.setAlignment(Element.ALIGN_CENTER);
            centerTitleCell.addElement(p2);

            Paragraph p3 = new Paragraph("CONSTABLE (GENERAL DUTY) RECRUITMENT EXAMINATION \u2013 2026", subTitle);
            p3.setAlignment(Element.ALIGN_CENTER);
            centerTitleCell.addElement(p3);

            Paragraph p4 = new Paragraph("ADMIT CARD", admitCardTitle);
            p4.setAlignment(Element.ALIGN_CENTER);
            centerTitleCell.addElement(p4);

            headerTable.addCell(centerTitleCell);

            // Right Logo (bsf_logo.png)
            PdfPCell rightLogoCell = new PdfPCell();
            rightLogoCell.setBorder(Rectangle.NO_BORDER);
            rightLogoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            rightLogoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            try {
                Image bsfLogo = loadLogoImage(logoDir, "bsf_logo");
                if (bsfLogo != null) {
                    bsfLogo.scaleToFit(50, 55);
                    bsfLogo.setAlignment(Image.ALIGN_CENTER);
                    rightLogoCell.addElement(bsfLogo);
                }
            } catch (Exception ignored) {}
            headerTable.addCell(rightLogoCell);

            document.add(headerTable);
            document.add(new Paragraph(" ", FontFactory.getFont(FontFactory.HELVETICA, 3)));

            // --- 2. CANDIDATE DETAILS TABLE ---
            PdfPTable detailsTable = new PdfPTable(5);
            detailsTable.setWidthPercentage(100);
            detailsTable.setWidths(new float[]{18f, 26f, 18f, 22f, 16f});

            // Row 1
            addCell(detailsTable, "Hall Ticket No:", thFont, true);
            addCell(detailsTable, candidate.getHallTicketNo(), tdFont, false);
            addCell(detailsTable, "Registration No:", thFont, true);
            addCell(detailsTable, candidate.getRegistrationNo(), tdFont, false);

            // Photo & Signature Box (Rowspan 7)
            PdfPCell photoSignCell = new PdfPCell();
            photoSignCell.setRowspan(7);
            photoSignCell.setPadding(3);
            photoSignCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            photoSignCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            // Load Photo (DB bytes first, then disk fallback)
            try {
                Image photo = StoragePathUtil.loadImageForPdf(
                        candidate.getPhotoData(),
                        candidate.getPhotoPath(),
                        StoragePathUtil.getPhotoDir(),
                        "D:\\ExamDate\\Output\\Extracted\\ExamDate\\female_photos",
                        "D:\\ExamDate\\photo");
                if (photo != null) {
                    photo.scaleToFit(80, 95);
                    photo.setAlignment(Image.ALIGN_CENTER);
                    photoSignCell.addElement(photo);
                } else {
                    Paragraph ph = new Paragraph("\nPHOTO\n\n", thFont);
                    ph.setAlignment(Element.ALIGN_CENTER);
                    photoSignCell.addElement(ph);
                }
            } catch (Exception e) {
                photoSignCell.addElement(new Paragraph("PHOTO", thFont));
            }

            // Load Signature (DB bytes first, then disk fallback)
            try {
                Image sign = StoragePathUtil.loadImageForPdf(
                        candidate.getSignatureData(),
                        candidate.getSignaturePath(),
                        StoragePathUtil.getSignatureDir(),
                        "D:\\ExamDate\\Output\\GeneratedSignatures",
                        "D:\\ExamDate\\signature");
                if (sign != null) {
                    sign.scaleToFit(80, 24);
                    sign.setAlignment(Image.ALIGN_CENTER);
                    photoSignCell.addElement(sign);
                } else {
                    Paragraph sg = new Paragraph("SIGNATURE", thFont);
                    sg.setAlignment(Element.ALIGN_CENTER);
                    photoSignCell.addElement(sg);
                }
            } catch (Exception e) {
                photoSignCell.addElement(new Paragraph("SIGNATURE", thFont));
            }
            detailsTable.addCell(photoSignCell);

            // Row 2
            addCell(detailsTable, "Application No:", thFont, true);
            addCell(detailsTable, candidate.getApplicationNumber(), tdFont, false);
            addCell(detailsTable, "Roll Number:", thFont, true);
            addCell(detailsTable, candidate.getRollNumber(), tdFont, false);

            // Row 3
            addCell(detailsTable, "Candidate Name:", thFont, true);
            addCell(detailsTable, candidate.getName(), tdFont, false);
            addCell(detailsTable, "Gender:", thFont, true);
            addCell(detailsTable, candidate.getGender(), tdFont, false);

            // Row 4
            addCell(detailsTable, "Post Name:", thFont, true);
            addCell(detailsTable, candidate.getPostName() != null ? candidate.getPostName() : "Assistant Engineer", tdFont, false);
            addCell(detailsTable, "Category:", thFont, true);
            addCell(detailsTable, candidate.getCategory() != null ? candidate.getCategory() : "General", tdFont, false);

            // Row 5
            addCell(detailsTable, "Father Name:", thFont, true);
            addCell(detailsTable, candidate.getFatherName(), tdFont, false);
            addCell(detailsTable, "Mother Name:", thFont, true);
            addCell(detailsTable, candidate.getMotherName(), tdFont, false);

            // Row 6
            addCell(detailsTable, "Date of Birth:", thFont, true);
            addCell(detailsTable, candidate.getDateOfBirth(), tdFont, false);
            addCell(detailsTable, "Aadhaar / ID Ref:", thFont, true);
            addCell(detailsTable, "[ID Verified]", tdFont, false);

            // Row 7
            addCell(detailsTable, "Mobile / Email:", thFont, true);
            PdfPCell contactCell = new PdfPCell(new Phrase((candidate.getMobile() != null ? candidate.getMobile() : "") + " / " + (candidate.getEmail() != null ? candidate.getEmail() : ""), tdFont));
            contactCell.setColspan(3);
            contactCell.setPadding(3);
            detailsTable.addCell(contactCell);

            // Section: Exam Schedule
            addSectionHeader(detailsTable, "EXAMINATION SCHEDULE & SHIFT DETAILS", secFont);

            addCell(detailsTable, "Reporting Date:", thFont, true);
            addCell(detailsTable, candidate.getReportingDate() != null ? candidate.getReportingDate() : candidate.getExamDate(), tdFont, false);
            addCell(detailsTable, "Reporting Time:", thFont, true);
            addCell(detailsTable, candidate.getReportingTime() != null ? candidate.getReportingTime() : "08:30 AM", tdFont, false, 2);

            addCell(detailsTable, "Gate Closing Time:", thFont, true);
            addCell(detailsTable, candidate.getGateClosingTime() != null ? candidate.getGateClosingTime() : "09:15 AM", tdFont, false);
            addCell(detailsTable, "Exam Time:", thFont, true);
            addCell(detailsTable, candidate.getExamTime() != null ? candidate.getExamTime() : "09:30 AM - 12:30 PM", tdFont, false, 2);

            addCell(detailsTable, "Exam Shift / Room:", thFont, true);
            String shiftVal = candidate.getExamShift() != null ? candidate.getExamShift() : "Shift 2";
            String roomVal = HallTicketGenerator.resolveRoomNumber(candidate.getRoomNumber(), roll);
            addCell(detailsTable, shiftVal + " (" + roomVal + ")", tdFont, false, 4);

            // Section: Test Center Venue
            addSectionHeader(detailsTable, "TEST CENTER VENUE DETAILS", secFont);

            addCell(detailsTable, "Center Code:", thFont, true);
            addCell(detailsTable, candidate.getCenterCode(), tdFont, false);
            addCell(detailsTable, "District:", thFont, true);
            addCell(detailsTable, candidate.getDistrict() != null ? candidate.getDistrict() : "Nellore", tdFont, false, 2);

            addCell(detailsTable, "State:", thFont, true);
            addCell(detailsTable, candidate.getState() != null ? candidate.getState() : "Andhra Pradesh", tdFont, false);
            addCell(detailsTable, "Exam Center:", thFont, true);
            addCell(detailsTable, candidate.getExamCenter(), tdFont, false, 2);

            addCell(detailsTable, "Full Venue Address:", thFont, true);
            String fullAddr = candidate.getCandidateAddress() != null ? candidate.getCandidateAddress() : "384-69, Balaji Nagar, Nellore, Andhra Pradesh";
            addCell(detailsTable, fullAddr, tdFont, false, 4);

            document.add(detailsTable);
            document.add(new Paragraph(" ", FontFactory.getFont(FontFactory.HELVETICA, 4)));

            // --- 3. BARCODE, QR CODE & CONTROLLER SIGNATURE ---
            PdfPTable footerTable = new PdfPTable(3);
            footerTable.setWidthPercentage(100);
            footerTable.setWidths(new float[]{35f, 30f, 35f});

            // 1D Barcode (Left)
            PdfPCell barcodeCell = new PdfPCell();
            barcodeCell.setBorder(Rectangle.NO_BORDER);
            barcodeCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            try {
                Barcode128 code128 = new Barcode128();
                code128.setCode(candidate.getHallTicketNo() != null ? candidate.getHallTicketNo() : roll);
                code128.setBarHeight(28f);
                code128.setX(1.1f);
                Image barcodeImg = code128.createImageWithBarcode(writer.getDirectContent(), null, null);
                barcodeImg.setAlignment(Image.ALIGN_CENTER);
                barcodeCell.addElement(barcodeImg);
            } catch (Exception ignored) {}
            footerTable.addCell(barcodeCell);

            // QR Code Box (Center)
            PdfPCell qrCell = new PdfPCell();
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);

            String qrPayload = QrCodeUtil.buildCandidatePayload(candidate, "Assigned Center", roomVal);
            Image qrImg = QrCodeUtil.generateQrImage(qrPayload, 70);
            if (qrImg != null) {
                qrImg.scaleAbsolute(48f, 48f);
                qrImg.setAlignment(Image.ALIGN_CENTER);
                qrCell.addElement(qrImg);
            } else {
                PdfPTable qrBox = new PdfPTable(1);
                qrBox.setWidthPercentage(40);
                PdfPCell innerBox = new PdfPCell(new Phrase("QR CODE", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7)));
                innerBox.setFixedHeight(40f);
                innerBox.setHorizontalAlignment(Element.ALIGN_CENTER);
                innerBox.setVerticalAlignment(Element.ALIGN_MIDDLE);
                qrBox.addCell(innerBox);
                qrCell.addElement(qrBox);
            }

            Paragraph qrLabel = new Paragraph("VERIFY QR", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7));
            qrLabel.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(qrLabel);
            footerTable.addCell(qrCell);

            // Controller of Exam Signature (Right)
            PdfPCell signCell = new PdfPCell();
            signCell.setBorder(Rectangle.NO_BORDER);
            signCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            Paragraph cTitle = new Paragraph("\nController of Exam", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10));
            cTitle.setAlignment(Element.ALIGN_CENTER);
            Paragraph cSub = new Paragraph("Authorized Signatory (BSF)", FontFactory.getFont(FontFactory.HELVETICA, 8));
            cSub.setAlignment(Element.ALIGN_CENTER);
            signCell.addElement(cTitle);
            signCell.addElement(cSub);
            footerTable.addCell(signCell);

            document.add(footerTable);
            document.add(new Paragraph(" ", FontFactory.getFont(FontFactory.HELVETICA, 3)));

            // --- 4. IMPORTANT INSTRUCTIONS FOR CANDIDATES ---
            Paragraph instrHeader = new Paragraph("IMPORTANT INSTRUCTIONS FOR CANDIDATES:", instrHeadFont);
            document.add(instrHeader);

            com.lowagie.text.List list = new com.lowagie.text.List(com.lowagie.text.List.ORDERED, 12);
            list.add(new ListItem("Bring a printed copy of this Admit Card along with an original valid Photo Identity Card (Passport, Driving License, Voter ID, PAN Card).", instrFont));
            list.add(new ListItem("Candidates must arrive strictly before the Gate Closing Time. No entry will be permitted under any circumstances after the gate closes.", instrFont));
            list.add(new ListItem("Electronic items including cell phones, smartwatches, calculators, and Bluetooth devices are strictly prohibited inside the exam hall.", instrFont));
            list.add(new ListItem("Retain this Admit Card safely for further stages of the selection process.", instrFont));
            document.add(list);

            document.close();
            writer.close();

            System.out.println(">>> Successfully generated Admit Card PDF at: " + filePath);
            return filePath;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Admit Card generation failed: " + e.getMessage());
        }
    }

    private void addCell(PdfPTable table, String text, Font font, boolean isHeader) {
        addCell(table, text, font, isHeader, 1);
    }

    private void addCell(PdfPTable table, String text, Font font, boolean isHeader, int colspan) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "—", font));
        if (colspan > 1) cell.setColspan(colspan);
        cell.setPadding(3f);
        if (isHeader) cell.setBackgroundColor(new java.awt.Color(248, 249, 250));
        table.addCell(cell);
    }

    private void addSectionHeader(PdfPTable table, String title, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(title, font));
        cell.setColspan(5);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(new java.awt.Color(232, 234, 237));
        cell.setPadding(2.5f);
        table.addCell(cell);
    }

    private File findFile(String baseDir, String baseName) {
        String[] extensions = {".png", ".jpg", ".jpeg", ".PNG", ".JPG", ".JPEG"};
        for (String ext : extensions) {
            File f = new File(baseDir, baseName + ext);
            if (f.exists()) return f;
        }
        return null;
    }

    /**
     * Generates and merges Admit Card PDFs for multiple candidates into a single PDF file.
     */
    public String generateBulkAdmitCards(List<Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        String outputDir = StoragePathUtil.getAdmitCardPdfDir();
        String mergedPath = outputDir + File.separator + "Bulk_AdmitCards.pdf";

        try {
            Document mergedDoc = new Document();
            PdfCopy copy = new PdfCopy(mergedDoc, new FileOutputStream(mergedPath));
            mergedDoc.open();

            for (Candidate c : candidates) {
                String singlePath = generateAdmitCard(c);
                if (singlePath == null) continue;
                PdfReader reader = new PdfReader(singlePath);
                int pages = reader.getNumberOfPages();
                for (int page = 1; page <= pages; page++) {
                    copy.addPage(copy.getImportedPage(reader, page));
                }
                reader.close();
            }

            mergedDoc.close();
            return mergedPath;
        } catch (Exception e) {
            throw new RuntimeException("Bulk Admit Card merge failed: " + e.getMessage(), e);
        }
    }

    private Image loadLogoImage(String logoDir, String baseName) {
        File diskFile = findFile(logoDir, baseName);
        if (diskFile != null && diskFile.exists()) {
            try {
                return Image.getInstance(diskFile.getAbsolutePath());
            } catch (Exception ignored) {
            }
        }
        String[] classPaths = {
                "/static/images/" + baseName + ".jpg",
                "/static/images/" + baseName + ".png"
        };
        for (String cp : classPaths) {
            try (InputStream is = AdmitCardGenerator.class.getResourceAsStream(cp)) {
                if (is != null) {
                    ByteArrayOutputStream buf = new ByteArrayOutputStream();
                    byte[] tmp = new byte[4096];
                    int len;
                    while ((len = is.read(tmp)) != -1) {
                        buf.write(tmp, 0, len);
                    }
                    return Image.getInstance(buf.toByteArray());
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}