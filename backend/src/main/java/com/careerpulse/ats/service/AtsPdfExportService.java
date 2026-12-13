package com.careerpulse.ats.service;

import com.careerpulse.ats.dto.AtsDtos.AtsReportResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class AtsPdfExportService {

    public byte[] generatePdf(AtsReportResponse r) {

        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            PdfCursor cursor = new PdfCursor(doc, fontBold, fontRegular);
            cursor.writeTitle("CareerPulse AI — ATS Compatibility Analysis Report");
            cursor.writeLine("Target Role: " + safe(r.targetJobTitle()), false);
            cursor.writeLine("Resume: " + safe(r.resumeFileName()) + "   |   Generated: "
                    + (r.createdAt() != null ? r.createdAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : ""), false);
            cursor.advance(8);

            cursor.writeHeading("Score Summary");
            cursor.writeLine("Overall ATS Compatibility Score: " + r.overallScore() + " / 100", true);
            cursor.writeLine("  • Skills Compatibility:      " + r.skillsScore() + "%", false);
            cursor.writeLine("  • Keyword Compatibility:     " + r.keywordScore() + "%", false);
            cursor.writeLine("  • Experience Relevance:      " + r.experienceScore() + "%", false);
            cursor.writeLine("  • Education Compatibility:   " + r.educationScore() + "%", false);
            cursor.writeLine("  • Formatting & Readability:  " + r.formattingScore() + "% (" + r.formattingRating() + ")", false);
            cursor.writeLine("  • Contact Info Validation:   " + (r.contactValid() ? "Valid (Email & Phone Detected)" : "Incomplete"), false);
            cursor.advance(8);

            cursor.writeHeading("Executive Feedback");
            cursor.writeWrapped(safe(r.summaryFeedback()), 92);
            cursor.advance(6);

            cursor.writeHeading("Matched Skills (" + r.matchedSkills().size() + ")");
            cursor.writeWrapped(r.matchedSkills().isEmpty() ? "None detected." : String.join(", ", r.matchedSkills()), 92);
            cursor.advance(6);

            cursor.writeHeading("Missing Skills (" + r.missingSkills().size() + ")");
            cursor.writeWrapped(r.missingSkills().isEmpty() ? "No critical skill gaps detected." : String.join(", ", r.missingSkills()), 92);
            cursor.advance(6);

            cursor.writeHeading("Missing Keywords (" + r.missingKeywords().size() + ")");
            cursor.writeWrapped(r.missingKeywords().isEmpty() ? "Strong keyword alignment." : String.join(", ", r.missingKeywords()), 92);
            cursor.advance(6);

            cursor.writeHeading("Section & Formatting Checks");
            for (String check : r.sectionChecks()) {
                cursor.writeWrapped("• " + check, 90);
            }
            cursor.advance(6);

            cursor.writeHeading("Actionable Improvement Suggestions");
            for (String sug : r.suggestions()) {
                cursor.writeWrapped("• " + sug, 90);
            }
            cursor.advance(10);

            cursor.writeHeading("Disclaimer");
            cursor.writeWrapped(safe(r.disclaimer()), 92);

            cursor.close();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to render ATS report PDF: " + ex.getMessage(), ex);
        }
    }

    private String safe(String s) {
        if (s == null) return "";
        return s.replaceAll("[\\r\\n]+", " ").replaceAll("[^\\x20-\\x7E]", " ").trim();
    }

    private static class PdfCursor {
        private final PDDocument doc;
        private final PDType1Font bold;
        private final PDType1Font regular;
        private PDPageContentStream stream;
        private float y = 750f;

        PdfCursor(PDDocument doc, PDType1Font bold, PDType1Font regular) throws IOException {
            this.doc = doc;
            this.bold = bold;
            this.regular = regular;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) stream.close();
            PDPage page = new PDPage(PDRectangle.LETTER);
            doc.addPage(page);
            stream = new PDPageContentStream(doc, page);
            y = 745f;
        }

        private void ensureSpace(float needed) throws IOException {
            if (y - needed < 55f) newPage();
        }

        void writeTitle(String text) throws IOException {
            ensureSpace(26);
            stream.beginText();
            stream.setFont(bold, 16);
            stream.newLineAtOffset(48, y);
            stream.showText(cleanAscii(text));
            stream.endText();
            y -= 24;
        }

        void writeHeading(String text) throws IOException {
            ensureSpace(20);
            stream.beginText();
            stream.setFont(bold, 12);
            stream.newLineAtOffset(48, y);
            stream.showText(cleanAscii(text));
            stream.endText();
            y -= 17;
        }

        void writeLine(String text, boolean isBold) throws IOException {
            ensureSpace(16);
            stream.beginText();
            stream.setFont(isBold ? bold : regular, 10);
            stream.newLineAtOffset(48, y);
            stream.showText(cleanAscii(text));
            stream.endText();
            y -= 14;
        }

        void writeWrapped(String text, int maxChars) throws IOException {
            for (String line : wrap(cleanAscii(text), maxChars)) {
                writeLine(line, false);
            }
        }

        void advance(float delta) {
            y -= delta;
        }

        void close() throws IOException {
            if (stream != null) stream.close();
        }

        private String cleanAscii(String s) {
            return s.replace("•", "-").replaceAll("[^\\x20-\\x7E]", " ");
        }

        private List<String> wrap(String text, int width) {
            List<String> lines = new ArrayList<>();
            if (text.isBlank()) return lines;
            String[] words = text.split("\\s+");
            StringBuilder current = new StringBuilder();
            for (String w : words) {
                if (current.length() + w.length() + 1 > width) {
                    lines.add(current.toString());
                    current = new StringBuilder(w);
                } else {
                    if (!current.isEmpty()) current.append(' ');
                    current.append(w);
                }
            }
            if (!current.isEmpty()) lines.add(current.toString());
            return lines;
        }
    }
}
