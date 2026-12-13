package com.careerpulse.resume.service;

import com.careerpulse.common.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;

@Component
public class DocumentTextExtractor {

    public String detectAndValidateType(MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume file cannot be empty.");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("Resume file exceeds maximum allowed size.");
        }

        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        String ext;
        if (originalName.endsWith(".pdf")) {
            ext = "PDF";
        } else if (originalName.endsWith(".docx")) {
            ext = "DOCX";
        } else if (originalName.endsWith(".doc")) {
            ext = "DOC";
        } else {
            throw new BadRequestException("Unsupported file format. Please upload a PDF, DOCX, or DOC resume.");
        }

        try {
            byte[] header = file.getBytes();
            if ("PDF".equals(ext) && !(header.length >= 4 && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F')) {
                throw new BadRequestException("Invalid PDF signature.");
            }
            if ("DOCX".equals(ext) && !(header.length >= 2 && header[0] == 'P' && header[1] == 'K')) {
                throw new BadRequestException("Invalid DOCX signature.");
            }
            if ("DOC".equals(ext) && !(header.length >= 4 && (header[0] & 0xFF) == 0xD0 && (header[1] & 0xFF) == 0xCF)) {
                throw new BadRequestException("Invalid DOC signature.");
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded file.");
        }

        return ext;
    }

    public String extractText(byte[] bytes, String fileType) {
        try {
            return switch (fileType) {
                case "PDF" -> extractPdf(bytes);
                case "DOCX" -> extractDocx(bytes);
                case "DOC" -> extractDoc(bytes);
                default -> throw new BadRequestException("Unsupported file type: " + fileType);
            };
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Failed to extract text from resume file: " + ex.getMessage());
        }
    }

    private String extractPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document).trim();
        }
    }

    private String extractDocx(byte[] bytes) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText().trim();
        }
    }

    private String extractDoc(byte[] bytes) throws IOException {
        try (HWPFDocument doc = new HWPFDocument(new ByteArrayInputStream(bytes));
             WordExtractor extractor = new WordExtractor(doc)) {
            return extractor.getText().trim();
        }
    }
}
