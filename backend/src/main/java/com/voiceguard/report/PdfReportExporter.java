package com.voiceguard.report;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.voiceguard.entity.InvestigationNote;
import com.voiceguard.entity.RcaReport;
import com.voiceguard.exception.BadRequestException;

/**
 * Generates downloadable PDF RCA Investigation Reports using OpenPDF (Module 7).
 */
@Component
public class PdfReportExporter {

    public byte[] exportToPdf(RcaReport report, List<InvestigationNote> notes) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(15, 23, 42));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(30, 64, 175));
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(30, 41, 59));
            Font boldBodyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(30, 41, 59));

            Paragraph title = new Paragraph("VoiceGuard — Root Cause Analysis (RCA) Report", titleFont);
            title.setSpacingAfter(4);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Simulated Voice AI Monitoring & Troubleshooting Report | Report ID: "
                            + report.getReportId() + " | Call ID: " + report.getCallRecord().getCallId(),
                    subtitleFont);
            subtitle.setSpacingAfter(14);
            document.add(subtitle);

            PdfPTable metaTable = new PdfPTable(2);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(14);
            addRow(metaTable, "Report ID", report.getReportId(), boldBodyFont, bodyFont);
            addRow(metaTable, "Call ID", report.getCallRecord().getCallId(), boldBodyFont, bodyFont);
            addRow(metaTable, "Affected Component", String.valueOf(report.getAffectedComponent()), boldBodyFont, bodyFont);
            addRow(metaTable, "Failure Category", String.valueOf(report.getFailureCategory()), boldBodyFont, bodyFont);
            addRow(metaTable, "Severity", String.valueOf(report.getSeverity()), boldBodyFont, bodyFont);
            addRow(metaTable, "Resolution Status", String.valueOf(report.getResolutionStatus()), boldBodyFont, bodyFont);
            addRow(metaTable, "Confidence Score", report.getConfidenceScore() + "%", boldBodyFont, bodyFont);
            addRow(metaTable, "Human Verified", report.isHumanVerified() ? "YES (Analyst Verified)" : "NO (Automated Hypothesis)", boldBodyFont, bodyFont);
            addRow(metaTable, "Investigation Time", String.valueOf(report.getInvestigationTimestamp()), boldBodyFont, bodyFont);
            document.add(metaTable);

            addSection(document, "1. Problem Description", report.getProblemDescription(), sectionFont, bodyFont);
            addSection(document, "2. Automated Suspected Root Cause", report.getSuspectedRootCause(), sectionFont, bodyFont);
            addSection(document, "3. Human-Verified Root Cause",
                    report.getVerifiedRootCause() != null ? report.getVerifiedRootCause() : "Pending analyst verification.",
                    sectionFont, bodyFont);
            addSection(document, "4. Supporting Evidence", report.getSupportingEvidence(), sectionFont, bodyFont);
            addSection(document, "5. Customer Impact", report.getCustomerImpact(), sectionFont, bodyFont);
            addSection(document, "6. Recommended Corrective Action", report.getRecommendedAction(), sectionFont, bodyFont);
            addSection(document, "7. Verification Results",
                    report.getVerificationResults() != null ? report.getVerificationResults() : "Not yet verified.",
                    sectionFont, bodyFont);

            Paragraph notesHeader = new Paragraph("8. Investigation Notes", sectionFont);
            notesHeader.setSpacingBefore(6);
            notesHeader.setSpacingAfter(6);
            document.add(notesHeader);

            if (notes.isEmpty()) {
                document.add(new Paragraph("No analyst notes recorded.", bodyFont));
            } else {
                PdfPTable notesTable = new PdfPTable(3);
                notesTable.setWidthPercentage(100);
                notesTable.setWidths(new float[] {2f, 2f, 6f});
                addHeaderCell(notesTable, "Author", boldBodyFont);
                addHeaderCell(notesTable, "Timestamp", boldBodyFont);
                addHeaderCell(notesTable, "Note", boldBodyFont);
                for (InvestigationNote note : notes) {
                    notesTable.addCell(new Phrase(note.getAuthor(), bodyFont));
                    notesTable.addCell(new Phrase(String.valueOf(note.getCreatedAt()), bodyFont));
                    notesTable.addCell(new Phrase(note.getNoteContent(), bodyFont));
                }
                document.add(notesTable);
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("Failed to generate RCA PDF report: " + ex.getMessage());
        }
    }

    private void addRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(new Color(241, 245, 249));
        labelCell.setPadding(6);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "-", valueFont));
        valueCell.setPadding(6);
        table.addCell(valueCell);
    }

    private void addHeaderCell(PdfPTable table, String title, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(title, font));
        cell.setBackgroundColor(new Color(226, 232, 240));
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addSection(Document doc, String heading, String content, Font headingFont, Font bodyFont) {
        Paragraph h = new Paragraph(heading, headingFont);
        h.setSpacingBefore(6);
        h.setSpacingAfter(3);
        doc.add(h);

        Paragraph body = new Paragraph(content != null ? content : "-", bodyFont);
        body.setSpacingAfter(6);
        doc.add(body);
    }
}
